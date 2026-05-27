package com.codemakers.aquaplus.data.datasource.local.dao

import com.codemakers.aquaplus.data.datasource.local.tables.RealmEmployeeRoute
import com.codemakers.aquaplus.data.datasource.local.tables.RealmReadingFormData
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.realm.kotlin.Realm
import io.realm.kotlin.UpdatePolicy
import io.realm.kotlin.ext.query
import io.realm.kotlin.notifications.ResultsChange
import io.realm.kotlin.query.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate

class ReadingFormDataDao(
    private val realm: Realm,
) {

    suspend fun getReadingFormDataByEmployeeRouteIdFlow(
        employeeRouteId: Int,
        personId: Int,
    ): RealmReadingFormData? {
        return withContext(Dispatchers.IO) {
            realm.query<RealmReadingFormData>("employeeRouteId = $0 AND personId == $1", employeeRouteId, personId)
                .first()
                .find()
        }
    }

    suspend fun getReadingFormDataByEmployeeRouteId(
        employeeRouteId: Int,
        personId: Int,
    ): RealmReadingFormData? {
        return withContext(Dispatchers.IO) {
            realm.query<RealmReadingFormData>("employeeRouteId = $0 AND personId == $1", employeeRouteId, personId)
                .first().find()
        }
    }

    suspend fun getAllReadingFormDataFlow(personId: Int): Flow<ResultsChange<RealmReadingFormData>> {
        return withContext(Dispatchers.IO) {
            realm.query<RealmReadingFormData>("personId == $0", personId).find().asFlow()
        }
    }

    suspend fun getAllReadingFormDataForSync(): List<RealmReadingFormData> {
        return withContext(Dispatchers.IO) {
            realm.query<RealmReadingFormData>("isSynced == $0 AND syncFailed == $1", false, false).find()
        }
    }

    suspend fun updateReadingFormDataIsSynced(
        employeeRouteId: Int,
        personId: Int,
    ) {
        try {
            realm.write {
                val dataToUpDate =
                    query<RealmReadingFormData>("employeeRouteId = $0 AND personId == $1", employeeRouteId, personId)
                        .first()
                        .find()
                if (dataToUpDate != null) {
                    dataToUpDate.isSynced = true
                }
            }
        } catch (e: Exception) {
            FirebaseCrashlytics.getInstance().recordException(e)
        }
    }

    suspend fun updateReadingFormDataSyncFailed(
        employeeRouteId: Int,
        personId: Int,
        errorMessage: String?,
    ) {
        realm.write {
            val dataToUpdate =
                query<RealmReadingFormData>("employeeRouteId = $0 AND personId == $1", employeeRouteId, personId)
                    .first()
                    .find()
            if (dataToUpdate != null) {
                dataToUpdate.syncFailed = true
                dataToUpdate.syncErrorMessage = errorMessage
            }
        }
    }

    suspend fun deleteOldSyncedReadingFormData() {
        try {
            val cutoffEpochDay = LocalDate.now().toEpochDay() - 1
            realm.write {
                val oldSyncedData = query<RealmReadingFormData>("isSynced == $0 AND dateEpochDay < $1", true, cutoffEpochDay).find()
                oldSyncedData.forEach { readingFormData ->
                    val employeeRoute = query<RealmEmployeeRoute>("id == $0 AND personId == $1", readingFormData.employeeRouteId, readingFormData.personId).first().find()
                    if (employeeRoute != null) {
                        delete(employeeRoute)
                    }
                }
                delete(oldSyncedData)
            }
        } catch (e: Exception) {
            FirebaseCrashlytics.getInstance().recordException(e)
        }
    }

    suspend fun saveNewReadingFormData(
        employeeRouteId: Int,
        meterReading: String,
        abnormalConsumption: Boolean?,
        observations: String,
        readingFormDataId: Long?,
        date: LocalDate,
        personId: Int,
        serial: String,
        meterStateId: Int?,
        usuarioCreacion: String,
    ) {
        val nextId = readingFormDataId ?: getNextReadingFormDataId()
        realm.write {
            val readingFormData = RealmReadingFormData().apply {
                this.id = nextId
                this.personId = personId
                this.employeeRouteId = employeeRouteId
                this.meterReading = meterReading
                this.abnormalConsumption = abnormalConsumption
                this.observations = observations
                this.serial = serial
                this.meterStateId = meterStateId
                this.dateEpochDay = date.toEpochDay()
                this.usuarioCreacion = usuarioCreacion
                this.isSynced = false
                this.syncFailed = false
                this.syncErrorMessage = null
            }
            copyToRealm(readingFormData, updatePolicy = UpdatePolicy.ALL)
        }
    }

    suspend fun updateReadingFormData(
        readingFormDataId: Long,
        meterReading: String,
        abnormalConsumption: Boolean?,
        observations: String,
        date: LocalDate,
        serial: String,
        meterStateId: Int?,
    ) {
        realm.write {
            val dataToUpdate = query<RealmReadingFormData>("id == $0", readingFormDataId).first().find()
            if (dataToUpdate != null) {
                dataToUpdate.meterReading = meterReading
                dataToUpdate.abnormalConsumption = abnormalConsumption
                dataToUpdate.observations = observations
                dataToUpdate.serial = serial
                dataToUpdate.meterStateId = meterStateId
                dataToUpdate.dateEpochDay = date.toEpochDay()
                dataToUpdate.isSynced = false
                dataToUpdate.syncFailed = false
                dataToUpdate.syncErrorMessage = null
            }
        }
    }

    private fun getNextReadingFormDataId(): Long {
        val maxId = realm.query<RealmReadingFormData>()
            .max<Long>("id")
            .find()
        return (maxId ?: 0L) + 1L
    }
}