package com.codemakers.aquaplus.ui.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.codemakers.aquaplus.domain.models.InvoiceRequest
import com.codemakers.aquaplus.domain.models.ReadRequest
import com.codemakers.aquaplus.domain.usecases.DeleteOldSyncedReadingFormDataUseCase
import com.codemakers.aquaplus.domain.usecases.GetAllReadingFormDataForSyncUseCase
import com.codemakers.aquaplus.domain.usecases.GetEmployeeRouteAndConfigByIdUseCase
import com.codemakers.aquaplus.domain.usecases.SendInvoiceUseCase
import com.codemakers.aquaplus.domain.usecases.UpdateReadingFormDataIsSyncedUseCase
import com.codemakers.aquaplus.domain.usecases.UpdateReadingFormDataSyncFailedUseCase
import com.codemakers.aquaplus.domain.usecases.FailedRouteSyncInfo
import com.codemakers.aquaplus.ui.models.Invoice
import com.google.firebase.crashlytics.FirebaseCrashlytics
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class SyncDataWorker(
    context: Context,
    params: WorkerParameters,
    private val sendInvoiceUseCase: SendInvoiceUseCase,
    private val getAllReadingFormDataForSyncUseCase: GetAllReadingFormDataForSyncUseCase,
    private val getEmployeeRouteAndConfigByIdUseCase: GetEmployeeRouteAndConfigByIdUseCase,
    private val updateReadingFormDataIsSyncedUseCase: UpdateReadingFormDataIsSyncedUseCase,
    private val updateReadingFormDataSyncFailedUseCase: UpdateReadingFormDataSyncFailedUseCase,
    private val deleteOldSyncedReadingFormDataUseCase: DeleteOldSyncedReadingFormDataUseCase,
) : CoroutineWorker(context, params) {

    private val dateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    override suspend fun doWork(): Result {
        return try {
            val syncResult = getAllReadingFormDataForSyncUseCase()
            val data = syncResult.getOrNull
            if (data.isNullOrEmpty()) return Result.failure()

            val groupedByPerson = data.groupBy { it.personId }

            var hasAnySuccess = false

            groupedByPerson.forEach { (personId, readingFormDataList) ->
                val request = mutableListOf<InvoiceRequest>()
                val employeeRouteIds = mutableListOf<Int>()

                readingFormDataList.forEach { readingFormData ->
                    val employeeRouteId = readingFormData.employeeRouteId
                    val routeResult = getEmployeeRouteAndConfigByIdUseCase(
                        employeeRouteId = employeeRouteId,
                        personId = personId,
                    )
                    val employeeRouteAndConfig = routeResult.getOrNull
                    val employeeRoute = employeeRouteAndConfig?.first
                    val employeeRouteConfig = employeeRouteAndConfig?.second

                    if (employeeRoute == null || employeeRouteConfig == null) return@forEach

                    val invoice = Invoice(
                        route = employeeRoute,
                        config = employeeRouteConfig,
                        data = readingFormData
                    )

                    employeeRouteIds.add(employeeRouteId)

                    request.add(
                        InvoiceRequest(
                            code = employeeRoute.codFactura.orEmpty(),
                            idContador = employeeRoute.id,
                            precio = invoice.totals.totalToPay,
                            meterStateId = readingFormData.meterStateId ?: 0,
                            serial = readingFormData.serial.orEmpty(),
                            consumo = invoice.reading.consumptionM3,
                            fechaEmision = LocalDate.now().format(dateFmt),
                            usuarioCreacion = readingFormData.usuarioCreacion,
                            lectura = ReadRequest(
                                meterReading = readingFormData.meterReading,
                                description = readingFormData.observations,
                                abnormalConsumption = readingFormData.abnormalConsumption == true
                            ),
                            codEstado = if (invoice.totals.totalToPay == 0.0) "PAG" else employeeRoute.estadoFactura?.codigo ?: "PEN",
                            cuotaSaldoCliente = employeeRoute.contador?.saldoCliente?.firstOrNull()?.valorCuota ?: 0.0
                        )
                    )
                }

                if (request.isEmpty()) return@forEach

                val requestResult = sendInvoiceUseCase(personId = personId, request = request)
                if (requestResult.isSuccess) {
                    val invoiceResponse = requestResult.getOrNull
                    val successfulIds = invoiceResponse?.allIds.orEmpty()
                    val successfulIdsToUpdate = employeeRouteIds.filter { it in successfulIds }

                    // Logs de trazabilidad para rutas fallidas y exitosas
                    val backendErrors = invoiceResponse?.errors.orEmpty()
                    if (backendErrors.isNotEmpty()) {
                        val failedRoutesInfo = backendErrors.mapNotNull { backendError ->
                            if (backendError.idEmpresaClienteContador in employeeRouteIds) {
                                FailedRouteSyncInfo(
                                    employeeRouteId = backendError.idEmpresaClienteContador,
                                    errorMessage = backendError.errorMessage
                                )
                            } else null
                        }
                        if (failedRoutesInfo.isNotEmpty()) {
                            println("SyncDataWorker: Rutas fallidas/pendientes reportadas con error: $failedRoutesInfo. Actualizando localmente como syncFailed = true.")
                            updateReadingFormDataSyncFailedUseCase(failedRoutesInfo)
                        }
                    }
                    if (successfulIdsToUpdate.isNotEmpty()) {
                        println("SyncDataWorker: Sincronizando de forma exitosa localmente las rutas: $successfulIdsToUpdate")
                        updateReadingFormDataIsSyncedUseCase(successfulIdsToUpdate)
                        hasAnySuccess = true
                    }
                }
            }

            deleteOldSyncedReadingFormDataUseCase()

            if (hasAnySuccess) Result.success() else Result.failure()
        } catch (e: Exception) {
            FirebaseCrashlytics.getInstance().recordException(e)
            Result.retry()
        }
    }
}