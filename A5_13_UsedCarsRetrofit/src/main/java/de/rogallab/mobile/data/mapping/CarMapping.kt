package de.rogallab.mobile.data.mapping

import de.rogallab.mobile.data.remote.dtos.CarDto
import de.rogallab.mobile.domain.entities.Car
import de.rogallab.mobile.data.remote.dtos.CarListItemDto
import de.rogallab.mobile.domain.readmodels.CarListItem
import de.rogallab.mobile.domain.readmodels.CarSelectItem
import de.rogallab.mobile.domain.readmodels.SellerCarItem

fun CarDto.toCar(): Car = Car(
   id = id,
   manufacturer = manufacturer,
   model = model,
   price = price,
   imagePaths = imageUrls,
   personId = personId,
)

fun Car.toCarDto(): CarDto = CarDto(
   id = id,
   manufacturer = manufacturer,
   model = model,
   price = price,
   imageUrls = imagePaths,
   personId = requireNotNull(personId) { "A car requires a seller." },
)

fun CarListItemDto.toCarListItem() = CarListItem(
   id = id,
   displayName = displayName,
   primaryImagePath = primaryImageUrl,
   price = price,
   sellerFullName = sellerFullName,
)

fun CarDto.toCarSelectItem() = CarSelectItem(
   id = id,
   displayName = "$manufacturer $model".trim(),
)

fun CarDto.toSellerCarItem() = SellerCarItem(
   id = id,
   displayName = "$manufacturer $model".trim(),
   primaryImagePath = imageUrls.firstOrNull(),
   price = price,
)
