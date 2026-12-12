package com.example.playlisstmaker.search.ui.view_model

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.playlisstmaker.R
import com.example.playlisstmaker.search.domain.SearchHistoryInteractor
import com.example.playlisstmaker.search.domain.SearchTracksInteractor
import com.example.playlisstmaker.search.domain.model.Track
import com.example.playlisstmaker.search.ui.state.SearchState
import com.example.playlisstmaker.utils.Constants
import com.example.playlisstmaker.utils.ResourceProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class SearchViewModel(
    private val searchTracksInteractor: SearchTracksInteractor,
    private val searchHistoryInteractor: SearchHistoryInteractor,
    private val resourceProvider: ResourceProvider
) : ViewModel() {

    private val stateLiveData = MutableLiveData<SearchState>()
    fun observeState(): LiveData<SearchState> = stateLiveData

    private var query: String = ""
    private var hasFocus: Boolean = false
    private var currentHistory: List<Track> = emptyList()
    private var searchJob: Job? = null


    init {
        viewModelScope.launch {
            searchHistoryInteractor.historyFlow.collect { history ->
                currentHistory = history
                if (query.isEmpty() && hasFocus) {
                    stateLiveData.value = if (history.isNotEmpty()) {
                        SearchState.History(history)
                    } else {
                        SearchState.Idle
                    }
                }
            }
        }
    }

    fun onQueryChanged(newQuery: String) {
        query = newQuery
        if (newQuery.isEmpty()) {
            updateState()
        } else {
            searchDebounce()
        }
    }

    fun onFocusChanged(focused: Boolean) {
        hasFocus = focused
        if (query.isEmpty()) {
            updateState()
        }
    }

    fun onClearQueryClicked() {
        query = ""
        updateState()
    }

    fun onRetryClicked() {
        performSearch()
    }

    fun onTrackClicked(track: Track) {
        viewModelScope.launch { searchHistoryInteractor.addTrack(track) }
    }

    fun onHistoryTrackClicked(track: Track) {
        viewModelScope.launch { searchHistoryInteractor.addTrack(track) }
    }

    fun onClearHistoryClicked() {
        viewModelScope.launch { searchHistoryInteractor.clearHistory() }
    }

    fun getQuery(): String = query
    private fun searchDebounce() {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(Constants.SEARCH_DEBOUNCE_DELAY.milliseconds)
            performSearch()
        }
    }

    private fun performSearch() {
        val currentQuery = query.trim()
        if (currentQuery.isEmpty()) return

        stateLiveData.postValue(SearchState.Loading)

        viewModelScope.launch {
            searchTracksInteractor.searchTracks(currentQuery)
                .collect { pair ->
                    val (tracks, errorMessage) = pair
                    if (errorMessage != null) {
                        stateLiveData.postValue(
                            SearchState.Error(
                                title = resourceProvider.getString(R.string.error_network_title),
                                subtitle = resourceProvider.getString(R.string.error_network_subtitle),
                                iconRes = R.drawable.ic_error_network_120,
                                showRetry = true
                            )
                        )
                    } else if (tracks != null) {
                        stateLiveData.postValue(
                            if (tracks.isNotEmpty()) {
                                SearchState.Content(tracks)
                            } else {
                                SearchState.Empty(
                                    title = resourceProvider.getString(R.string.empty_result),
                                    iconRes = R.drawable.ic_error_empty_120
                                )
                            }
                        )
                    }
                }
        }
    }

    private fun updateState() {
        when {
            stateLiveData.value is SearchState.Loading -> return
            query.isEmpty() && hasFocus && currentHistory.isNotEmpty() ->
                stateLiveData.value = SearchState.History(currentHistory)

            query.isEmpty() ->
                stateLiveData.value = SearchState.Idle
        }
    }
}


