package com.example.fieldbook.feature.visits.data.remote

import com.example.fieldbook.feature.visits.domain.model.Visit

interface VisitApi {
    /** Uploads one visit. Throws on failure. Uploading the same id twice must be safe. */
    suspend fun upload(visit: Visit)
}

/** Stands in for an IOException, which isn't available in common code. */
class NetworkException(message: String) : Exception(message)
