package com.example.playlisstmaker.player.ui.view_model


import android.media.MediaPlayer
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.playlisstmaker.player.domain.model.AudioPlayerState
import com.example.playlisstmaker.player.ui.state.PlayerScreenState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

class AudioPlayerViewModel(
    private val url: String
) : ViewModel() {

    private val mediaPlayer = MediaPlayer()
    private var playerState: AudioPlayerState = AudioPlayerState.Default

    //LiveData состояние плеера
    private val playerStateLiveData = MutableLiveData(PlayerScreenState())
    private var timerJob: Job? = null
    fun observeState(): LiveData<PlayerScreenState> = playerStateLiveData


    private val timeFormatter = SimpleDateFormat(TIME_FORMAT, Locale.getDefault())

    init {
        preparePlayer(url)
    }

    fun playPause() {
        when (playerState) {
            is AudioPlayerState.Playing -> pausePlayer()
            is AudioPlayerState.Prepared, is AudioPlayerState.Paused -> startPlayer()
            AudioPlayerState.Default -> Log.d(TAG, "Player isn't ready")
        }
    }

    fun onPause() {
        if (playerState is AudioPlayerState.Playing) {
            pausePlayer()
        }
    }

    private fun preparePlayer(url: String) {
        if (url.isEmpty()) {
            Log.d(TAG, "Track doesn't contain previewUrl")
            return
        }

        try {
            mediaPlayer.setDataSource(url)
//Плеер готов
            mediaPlayer.setOnPreparedListener {
                playerState = AudioPlayerState.Prepared
                updateState()
            }
//трек доиграл. сбрасываем прогресс
            mediaPlayer.setOnCompletionListener {
                playerState = AudioPlayerState.Prepared
                updateState(progress = PlayerScreenState.DEFAULT_TIME)
                timerJob?.cancel()
            }
//При ошибке
            mediaPlayer.setOnErrorListener { _, what, extra ->
                Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                playerState = AudioPlayerState.Default
                updateState()
                true
            }
//Асинхонная подготовка
            mediaPlayer.prepareAsync()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to prepare MediaPlayer", e)
            playerState = AudioPlayerState.Default
            updateState()
        }
    }

    private fun startPlayer() {
        mediaPlayer.start()
        playerState = AudioPlayerState.Playing(PlayerScreenState.DEFAULT_TIME)
        updateState()
        startTimer()
    }

    private fun pausePlayer() {
        mediaPlayer.pause()
        timerJob?.cancel()
        playerState = AudioPlayerState.Paused(formatTime(mediaPlayer.currentPosition))
        updateState()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (mediaPlayer.isPlaying) {
                delay(UPDATE_INTERVAL.milliseconds)
                updateState(progress = formatTime(mediaPlayer.currentPosition))
            }
        }
    }

    private fun formatTime(millis: Int): String {
        return timeFormatter.format(millis)
    }

    private fun updateState(
        state: AudioPlayerState = playerState,
        progress: String = playerStateLiveData.value?.progressTime
            ?: PlayerScreenState.DEFAULT_TIME
    ) {
        playerStateLiveData.postValue(PlayerScreenState(state, progress))
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        mediaPlayer.release()
        Log.d(TAG, "ViewModel cleared, MediaPlayer released")
    }

    companion object {
        private const val TAG = "AudioPlayerViewModel"
        private const val UPDATE_INTERVAL = 300L
        private const val TIME_FORMAT = "mm:ss"
    }
}