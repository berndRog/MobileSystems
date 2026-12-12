package de.rogallab.mobile.data.remote.dtos

import kotlinx.serialization.Serializable

@Serializable
data class SourceDto(
   val id: String? = null,
   val name: String? = null,
)

/*
 * Didaktik und Lernziele
 *
 * Der Quellen-DTO erhält die externen Felder id und name mit nullable Defaults.
 * Das Domain-Mapping verwendet den normalisierten Namen; die API-ID bleibt
 * für die Prüfung des vollständigen Transportvertrags erhalten.
 */
