package com.example.playlisstmaker.search.domain

import com.example.playlisstmaker.search.domain.model.Track
import com.example.playlisstmaker.utils.Resource
import kotlinx.coroutines.flow.Flow

interface TracksRepository {
    fun searchTracks(expression: String): Flow<Resource<List<Track>>>
}