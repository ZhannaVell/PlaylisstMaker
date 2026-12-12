package com.example.playlisstmaker.search.domain

import com.example.playlisstmaker.search.domain.model.Track
import kotlinx.coroutines.flow.Flow

interface SearchTracksInteractor {
    fun searchTracks(expression: String): Flow<Pair<List<Track>?, String?>>
}