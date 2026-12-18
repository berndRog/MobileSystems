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
