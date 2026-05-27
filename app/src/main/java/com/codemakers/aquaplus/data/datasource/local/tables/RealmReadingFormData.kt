package com.codemakers.aquaplus.data.datasource.local.tables

import com.codemakers.aquaplus.domain.models.ReadingFormData
import io.realm.kotlin.types.RealmObject
import io.realm.kotlin.types.annotations.Index
import io.realm.kotlin.types.annotations.PrimaryKey
import java.time.LocalDate

open class RealmReadingFormData : RealmObject {
    @PrimaryKey
    var id: Long = 0
    
    @Index
    var personId: Int = 0

    @Index
    var employeeRouteId: Int = 0
    
    var meterReading: String = ""
    var abnormalConsumption: Boolean? = null
    var observations: String = ""
    var serial: String = ""
    var meterStateId: Int? = null
    var dateEpochDay: Long = 0L
    var usuarioCreacion: String = ""
    
    @Index
    var isSynced: Boolean = false

    @Index
    var syncFailed: Boolean = false

    var syncErrorMessage: String? = null
}

fun RealmReadingFormData.toDomain(): ReadingFormData = ReadingFormData(
    id = id,
    personId = personId,
    employeeRouteId = employeeRouteId,
    meterReading = meterReading,
    abnormalConsumption = abnormalConsumption,
    observations = observations,
    date = LocalDate.ofEpochDay(dateEpochDay),
    isSynced = isSynced,
    syncFailed = syncFailed,
    syncErrorMessage = syncErrorMessage,
    serial = serial,
    meterStateId = meterStateId,
    usuarioCreacion = usuarioCreacion,
)