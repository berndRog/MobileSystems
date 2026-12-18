package de.rogallab.mobile.data.readmodels

import de.rogallab.mobile.data.mapping.toCarListItem
import de.rogallab.mobile.data.mapping.toCarSelectItem
import de.rogallab.mobile.data.mapping.toSellerCarItem
import de.rogallab.mobile.data.remote.ICarWebservice
import de.rogallab.mobile.domain.readmodels.ICarReadModel
import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.domain.readmodels.CarSelectItem
import de.rogallab.mobile.domain.readmodels.SellerCarItem
import de.rogallab.mobile.shared.data.network.NetworkExceptionMapper
import de.rogallab.mobile.shared.domain.utilities.resultOf

class CarReadModel(
   private val _webservice: ICarWebservice,
   private val _networkExceptionMapper: NetworkExceptionMapper,
) : ICarReadModel {
   // Ein Request genügt. Der Server verbindet Auto, Verkäufer und Hauptbild.
   override suspend fun selectListItems(): Result<List<CarListItem>> =
      resultOf(
         block = { _webservice.getListItems().map { it.toCarListItem() } },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun selectSelectItems(): Result<List<CarSelectItem>> =
      resultOf(
         block = { _webservice.getAll().map { it.toCarSelectItem() } },
         mapException = _networkExceptionMapper::map,
      )

   override suspend fun findBySellerId(sellerId: String): Result<List<SellerCarItem>> =
      resultOf(
         block = { _webservice.getByPersonId(sellerId).map { it.toSellerCarItem() } },
         mapException = _networkExceptionMapper::map,
      )
}

/*
 * Didaktik
 * Die Liste zeigt Auto und Verkäufer. Beide Werte stehen in verschiedenen
 * Tabellen. In A5_02 verbindet das SQL im DAO die Tabellen. Hier erledigt das
 * der Server mit GET /cars/list-items.
 *
 * Die App könnte auch alle Autos und alle Personen laden und selbst
 * verbinden. Dann würde sie zwei vollständige Bestände übertragen. Der Server
 * hat die Daten und den Index. Er liefert genau die Zeilen der Liste.
 *
 * Lernziele
 * - Sie können begründen, warum ein JOIN auf den Server gehört.
 * - Sie können ein ReadModel auf einen einzigen Request zurückführen.
 */
