package com.codemakers.aquaplus.data.datasource.local.dao

import com.codemakers.aquaplus.data.datasource.local.tables.RealmConcepto
import com.codemakers.aquaplus.data.datasource.local.tables.RealmConfig
import com.codemakers.aquaplus.data.datasource.local.tables.RealmContador
import com.codemakers.aquaplus.data.datasource.local.tables.RealmDeudaAbonoSaldo
import com.codemakers.aquaplus.data.datasource.local.tables.RealmDeudaCliente
import com.codemakers.aquaplus.data.datasource.local.tables.RealmDireccion
import com.codemakers.aquaplus.data.datasource.local.tables.RealmEmployeeRoute
import com.codemakers.aquaplus.data.datasource.local.tables.RealmEmployeeRouteConfig
import com.codemakers.aquaplus.data.datasource.local.tables.RealmEmpresa
import com.codemakers.aquaplus.data.datasource.local.tables.RealmEstadoFactura
import com.codemakers.aquaplus.data.datasource.local.tables.RealmEstadoMedidor
import com.codemakers.aquaplus.data.datasource.local.tables.RealmSaldoCliente
import com.codemakers.aquaplus.data.datasource.local.tables.RealmGenericEmpresa
import com.codemakers.aquaplus.data.datasource.local.tables.RealmHistoricoConsumo
import com.codemakers.aquaplus.data.datasource.local.tables.RealmParametrosEmpresa
import com.codemakers.aquaplus.data.datasource.local.tables.RealmRangoConsumo
import com.codemakers.aquaplus.data.datasource.local.tables.RealmPersonaCliente
import com.codemakers.aquaplus.data.datasource.local.tables.RealmTarifaContador
import com.codemakers.aquaplus.data.datasource.local.tables.RealmTarifaConcepto
import com.codemakers.aquaplus.data.datasource.local.tables.RealmTarifaEmpresa
import com.codemakers.aquaplus.data.datasource.local.tables.RealmTipoConcepto
import com.codemakers.aquaplus.data.datasource.local.tables.RealmTipoTarifa
import com.codemakers.aquaplus.data.datasource.local.tables.RealmTipoUso
import com.codemakers.aquaplus.data.datasource.local.tables.RealmTipoUsoWrapper
import com.codemakers.aquaplus.data.datasource.local.tables.RealmUltimaFactura
import com.codemakers.aquaplus.data.datasource.local.tables.RealmReadingFormData
import com.codemakers.aquaplus.data.datasource.local.tables.RealmValorEstrato
import com.codemakers.aquaplus.data.datasource.local.tables.RealmValorMc
import com.codemakers.aquaplus.data.models.response.EmployeeRouteConfigDto
import com.codemakers.aquaplus.data.models.response.EmployeeRouteResponseDto
import io.realm.kotlin.Realm
import io.realm.kotlin.UpdatePolicy
import io.realm.kotlin.ext.query
import io.realm.kotlin.ext.realmListOf
import io.realm.kotlin.notifications.ResultsChange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class EmployeeRouteDao(
    private val realm: Realm,
) {

    suspend fun getAllEmployeeRouteFlow(personId: Int): List<RealmEmployeeRoute> {
        return withContext(Dispatchers.IO) {
            realm.query<RealmEmployeeRoute>("personId == $0", personId).find()
        }
    }

    suspend fun getAllEmployeeRouteConfigFlow(personId: Int): Flow<ResultsChange<RealmEmployeeRouteConfig>> {
        return withContext(Dispatchers.IO) {
            realm.query<RealmEmployeeRouteConfig>("personId == $0", personId).find().asFlow()
        }
    }

    suspend fun getEmployeeRouteByIdFlow(id: Int, personId: Int): RealmEmployeeRoute? {
        return withContext(Dispatchers.IO) {
            realm.query<RealmEmployeeRoute>("id == $0 AND personId == $1", id, personId)
                .first()
                .find()
        }
    }

    suspend fun getEmployeeRouteById(id: Int, personId: Int): RealmEmployeeRoute? {
        return withContext(Dispatchers.IO) {
            realm.query<RealmEmployeeRoute>("id == $0 AND personId == $1", id, personId)
                .first()
                .find()
        }
    }

    suspend fun getEmployeeRouteConfigByIdFlow(
        empresaId: Int,
        personId: Int
    ): RealmEmployeeRouteConfig? {
        return withContext(Dispatchers.IO) {
            realm.query<RealmEmployeeRouteConfig>(
                "id == $0 AND personId == $1",
                empresaId,
                personId
            )
                .first()
                .find()
        }
    }

    suspend fun getEmployeeRouteConfigById(
        empresaId: Int,
        personId: Int
    ): RealmEmployeeRouteConfig? {
        return withContext(Dispatchers.IO) {
            realm.query<RealmEmployeeRouteConfig>(
                "id == $0 AND personId == $1",
                empresaId,
                personId
            )
                .first()
                .find()
        }
    }

    suspend fun saveEmployeeRoutes(
        dataList: List<EmployeeRouteResponseDto>,
        personId: Int,
    ) {
        realm.write {
            val newRouteIds = dataList.map { it.empresaClienteContador.id }

            // Obtener rutas locales actuales para este personId
            val oldRoutes = query<RealmEmployeeRoute>("personId == $0", personId).find()

            // Filtrar solo las rutas obsoletas que NO tienen lecturas pendientes de sincronización
            val routesToDelete = oldRoutes.filter { route ->
                !newRouteIds.contains(route.id) &&
                query<RealmReadingFormData>(
                    "employeeRouteId == $0 AND personId == $1 AND isSynced == false",
                    route.id,
                    personId
                ).first().find() == null
            }

            // Eliminar solo las rutas seleccionadas
            routesToDelete.forEach { route ->
                delete(route)
            }

            // Guardar nuevas rutas
            dataList.forEach { data ->
                val empresaData = RealmEmpresa().apply {
                    id = data.empresaClienteContador.empresa.id
                    nit = data.empresaClienteContador.empresa.nit
                    codigo = data.empresaClienteContador.empresa.codigo
                    nombre = data.empresaClienteContador.empresa.nombre
                    activo = data.empresaClienteContador.empresa.activo
                    direccion = RealmDireccion().apply {
                        ciudad = data.empresaClienteContador.empresa.direccion?.ciudad
                        descripcion = data.empresaClienteContador.empresa.direccion?.descripcion
                        departamento = data.empresaClienteContador.empresa.direccion?.departamento
                    }
                }

                val tarifaContadorList = data.empresaClienteContador.contador.tarifaContador?.map {
                    RealmTarifaContador().apply {
                        aplica = it.aplica
                        idTipoTarifa = it.idTipoTarifa
                    }
                }

                val tarifaConceptoList = data.empresaClienteContador.contador.tarifaConcepto?.map {
                    RealmTarifaConcepto().apply {
                        aplica = it.aplica
                        idTipoTarifa = it.idTipoTarifa
                        idTipoConcepto = it.idTipoConcepto
                    }
                }

                val consumo = data.empresaClienteContador.contador.historicoConsumo?.map {
                    RealmHistoricoConsumo().apply {
                        mes = it.mes
                        consumo = it.consumo
                        precio = it.precio
                        fechaLectura = it.fechaLectura
                    }
                }

                val saldoClienteList = data.empresaClienteContador.contador.saldoCliente?.map {
                    RealmSaldoCliente().apply {
                        id = it.id
                        saldoTotal = it.saldoTotal
                        valorCuota = it.valorCuota
                        numeroCuotas = it.numeroCuotas
                        saldoAplicado = it.saldoAplicado
                        cuotasAplicadas = it.cuotasAplicadas
                        saldoDisponible = it.saldoDisponible
                        cuotasDisponibles = it.cuotasDisponibles
                    }
                }

                val contadorData = RealmContador().apply {
                    id = data.empresaClienteContador.contador.id
                    nuid = data.empresaClienteContador.contador.nuid
                    ruta = data.empresaClienteContador.contador.ruta
                    serial = data.empresaClienteContador.contador.serial
                    digitos = data.empresaClienteContador.contador.digitos
                    estrato = data.empresaClienteContador.contador.estrato
                    idTipoUso = data.empresaClienteContador.contador.idTipoUso
                    matricula = data.empresaClienteContador.contador.matricula
                    nombreTipoUso = data.empresaClienteContador.contador.nombreTipoUso
                    idTipoContador = data.empresaClienteContador.contador.idTipoContador
                    tarifaContador =
                        realmListOf<RealmTarifaContador>().apply { addAll(tarifaContadorList.orEmpty()) }
                    tarifaConcepto =
                        realmListOf<RealmTarifaConcepto>().apply { addAll(tarifaConceptoList.orEmpty()) }
                    deudaAbonoSaldo = RealmDeudaAbonoSaldo().apply {
                        deudaTotal = data.empresaClienteContador.contador.deudaAbonoSaldo.deudaTotal
                        moraActual = data.empresaClienteContador.contador.deudaAbonoSaldo.moraActual
                        abonosTotal = data.empresaClienteContador.contador.deudaAbonoSaldo.abonosTotal
                    }
                    promedioConsumo = data.empresaClienteContador.contador.promedioConsumo
                    fechaInstalacion = data.empresaClienteContador.contador.fechaInstalacion
                    historicoConsumo =
                        realmListOf<RealmHistoricoConsumo>().apply { addAll(consumo.orEmpty()) }
                    idEstadoContador = data.empresaClienteContador.contador.idEstadoContador
                    lecturaProyectada = data.empresaClienteContador.contador.lecturaProyectada
                    nombreTipoContador = data.empresaClienteContador.contador.nombreTipoContador
                    nombreEstadoContador = data.empresaClienteContador.contador.nombreEstadoContador
                    valorAforo = data.empresaClienteContador.contador.valorAforo
                    saldoCliente =
                        realmListOf<RealmSaldoCliente>().apply { addAll(saldoClienteList.orEmpty()) }
                }

                val direccionData = RealmDireccion().apply {
                    ciudad = data.empresaClienteContador.personaCliente.direccion.ciudad
                    descripcion = data.empresaClienteContador.personaCliente.direccion.descripcion
                    departamento = data.empresaClienteContador.personaCliente.direccion.departamento
                    corregimiento = data.empresaClienteContador.personaCliente.direccion.corregimiento
                }

                val deudaClienteList = data.empresaClienteContador.personaCliente.deudaCliente?.map {
                    RealmDeudaCliente().apply {
                        nuevoSaldo = it.nuevoSaldo
                        valorCuota = it.valorCuota
                        idTipoDeuda = it.idTipoDeuda
                        numeroCuotas = it.numeroCuotas
                        codigoTipoDeuda = it.codigoTipoDeuda
                        nombreTipoDeuda = it.nombreTipoDeuda
                        abonosRealizados = it.abonosRealizados
                        cuotasCanceladas = it.cuotasCanceladas
                        cuotasPendientes = it.cuotasPendientes
                    }
                }

                val personaClienteData = RealmPersonaCliente().apply {
                    id = data.empresaClienteContador.personaCliente.id
                    codigo = data.empresaClienteContador.personaCliente.codigo
                    direccion = direccionData
                    deudaCliente =
                        realmListOf<RealmDeudaCliente>().apply { addAll(deudaClienteList.orEmpty()) }
                    discapacidad = data.empresaClienteContador.personaCliente.discapacidad
                    numeroCedula = data.empresaClienteContador.personaCliente.numeroCedula
                    primerNombre = data.empresaClienteContador.personaCliente.primerNombre
                    segundoNombre = data.empresaClienteContador.personaCliente.segundoNombre
                    primerApellido = data.empresaClienteContador.personaCliente.primerApellido
                    segundoApellido = data.empresaClienteContador.personaCliente.segundoApellido
                }

                val ultimaFacturaData = RealmUltimaFactura().apply {
                    fecha = data.empresaClienteContador.ultimaFactura?.fecha
                    codigo = data.empresaClienteContador.ultimaFactura?.codigo
                    precio = data.empresaClienteContador.ultimaFactura?.precio
                    lectura = data.empresaClienteContador.ultimaFactura?.lectura
                }

                val estadoFacturaData = data.empresaClienteContador.estadoFactura?.let {
                    RealmEstadoFactura().apply {
                        id = it.idEstado
                        codigo = it.codigoEstado
                        nombre = it.nombreEstado
                    }
                }

                val employeeRoute = RealmEmployeeRoute().apply {
                    id = data.empresaClienteContador.id
                    this.personId = personId
                    codFactura = data.empresaClienteContador.codFactura
                    codConvenio = data.empresaClienteContador.codConvenio
                    empresa = empresaData
                    contador = contadorData
                    personaCliente = personaClienteData
                    ultimaFactura = ultimaFacturaData
                    periodoFacturado = data.empresaClienteContador.periodoFacturado
                    codigoBarras = data.empresaClienteContador.codigoBarras
                    estadoFactura = estadoFacturaData
                }

                copyToRealm(employeeRoute, updatePolicy = UpdatePolicy.ALL)
            }
        }
    }

    suspend fun saveNewEmployeeRouteConfig(
        data: EmployeeRouteConfigDto,
        personId: Int,
    ) {
        realm.write {
            val newConfigId = data.config?.empresa?.id ?: 0

            // 1. Obtener los IDs de empresa de todas las rutas activas actuales
            val activeRoutes = query<RealmEmployeeRoute>("personId == $0", personId).find()
            val activeEmpresaIds = activeRoutes.mapNotNull { it.empresa?.id }.toMutableSet()

            // 2. Buscar explícitamente las lecturas pendientes de sincronizar
            val unsyncedReadings = query<RealmReadingFormData>("personId == $0 AND isSynced == false", personId).find()

            // 3. Añadir los IDs de empresa de las rutas asociadas a lecturas pendientes
            unsyncedReadings.forEach { reading ->
                val route = query<RealmEmployeeRoute>("id == $0 AND personId == $1", reading.employeeRouteId, personId).first().find()
                route?.empresa?.id?.let { activeEmpresaIds.add(it) }
            }

            // Obtener configuraciones de ruta guardadas localmente para este operario
            val oldConfigs = query<RealmEmployeeRouteConfig>("personId == $0", personId).find()

            // Filtrar configuraciones obsoletas que no coincidan con la nueva y cuyas empresas ya no tengan rutas activas o pendientes
            val configsToDelete = oldConfigs.filter { config ->
                config.id != newConfigId && !activeEmpresaIds.contains(config.id)
            }

            // Eliminar configuraciones obsoletas
            configsToDelete.forEach { config ->
                delete(config)
            }

            val empresaData = RealmEmpresa().apply {
                id = data.config?.empresa?.id
                nit = data.config?.empresa?.nit
                codigo = data.config?.empresa?.codigo
                nombre = data.config?.empresa?.nombre
                activo = data.config?.empresa?.activo
                direccion = RealmDireccion().apply {
                    ciudad = data.config?.empresa?.direccion?.ciudad
                    descripcion = data.config?.empresa?.direccion?.descripcion
                    departamento = data.config?.empresa?.direccion?.departamento
                    corregimiento = data.config?.empresa?.direccion?.corregimiento
                }
                logoEmpresa = RealmGenericEmpresa().apply {
                    nombre = data.config?.empresa?.logoEmpresa?.nombre
                    imagen = data.config?.empresa?.logoEmpresa?.imagen
                }
                puntosPago = realmListOf<RealmGenericEmpresa>().apply {
                    val puntosPagoList = data.config?.empresa?.puntosPago?.map {
                        RealmGenericEmpresa().apply {
                            nombre = it.nombre
                            imagen = it.imagen
                        }
                    }
                    addAll(puntosPagoList.orEmpty())
                }
                codigoQr = RealmGenericEmpresa().apply {
                    nombre = data.config?.empresa?.codigoQr?.nombre
                    imagen = data.config?.empresa?.codigoQr?.imagen
                }
                correoEmpresa = data.config?.empresa?.correoEmpresa
                telefonoEmpresa = data.config?.empresa?.telefonoEmpresa
                piePagina = data.config?.empresa?.piePagina
                avisoFactura = data.config?.empresa?.avisoFactura
            }
            val tipoUsoData = data.config?.tipoUso?.let {
                RealmTipoUsoWrapper().apply {
                    this.data = realmListOf<RealmTipoUso>().apply {
                        val tipoUsoList = it.data?.mapNotNull { tipoUso ->
                            RealmTipoUso().apply {
                                id = tipoUso.id
                                activo = tipoUso.activo
                                codigo = tipoUso.codigo
                                nombre = tipoUso.nombre
                                descripcion = tipoUso.descripcion
                                valor = tipoUso.valor
                                valoresEstrato = realmListOf<RealmValorEstrato>().apply {
                                    val veList = tipoUso.valoresEstrato?.mapNotNull { ve ->
                                        RealmValorEstrato().apply {
                                            id = ve.id
                                            valor = ve.valor
                                            estrato = ve.estrato
                                        }
                                    }
                                    addAll(veList.orEmpty())
                                }
                            }
                        }
                        addAll(tipoUsoList.orEmpty())
                    }
                }
            }
            val estadosMedidorData = realmListOf<RealmEstadoMedidor>().apply {
                val estadosData = data.config?.estadosMedidor?.map { estado ->
                    RealmEstadoMedidor().apply {
                        id = estado.id
                        codigo = estado.codigo
                        descripcion = estado.descripcion
                    }
                }
                addAll(estadosData.orEmpty())
            }
            val estadosFacturaData = realmListOf<RealmEstadoFactura>().apply {
                val estadosData = data.config?.estadosFactura?.map { estado ->
                    RealmEstadoFactura().apply {
                        id = estado.id
                        codigo = estado.codigo
                        nombre = estado.nombre
                    }
                }
                addAll(estadosData.orEmpty())
            }
            val tarifasEmpresaData = realmListOf<RealmTarifaEmpresa>().apply {
                val tarifasList = data.config?.tarifasEmpresa?.map { tarifasEmpresa ->
                    RealmTarifaEmpresa().apply {
                        id = tarifasEmpresa.id
                        empresa = tarifasEmpresa.empresa
                        valorMc = realmListOf<RealmValorMc>().apply {
                            val valorMcData = tarifasEmpresa.valorMc?.map { valorMc ->
                                RealmValorMc().apply {
                                    id = valorMc.id
                                    rango = valorMc.rango
                                    valor = valorMc.valor
                                    codigo = valorMc.codigo
                                    nombre = valorMc.nombre
                                    estrato = valorMc.estrato
                                    tipoUso = valorMc.tipoUso?.let { tipoUso ->
                                        RealmTipoUso().apply {
                                            id = tipoUso.id
                                            activo = tipoUso.activo
                                            codigo = tipoUso.codigo
                                            nombre = tipoUso.nombre
                                            descripcion = tipoUso.descripcion
                                            valor = null
                                            valoresEstrato = realmListOf<RealmValorEstrato>()
                                        }
                                    }
                                }
                            }
                            addAll(valorMcData.orEmpty())
                        }
                        tipoTarifa = RealmTipoTarifa().apply {
                            id = tarifasEmpresa.tipoTarifa?.id
                            codigo = tarifasEmpresa.tipoTarifa?.codigo
                            nombre = tarifasEmpresa.tipoTarifa?.nombre
                            descripcion = tarifasEmpresa.tipoTarifa?.descripcion
                        }
                        rangoConsumo = tarifasEmpresa.rangoConsumo?.let { rangoConsumo ->
                            RealmRangoConsumo().apply {
                                consuBasico = rangoConsumo.consuBasico
                                consuSuntuario = rangoConsumo.consuSuntuario
                                consuComplementario = rangoConsumo.consuComplementario
                            }
                        }
                        conceptos = realmListOf<RealmConcepto>().apply {
                            val conceptosList = tarifasEmpresa.conceptos?.map { concepto ->
                                RealmConcepto().apply {
                                    id = concepto.id
                                    valor = concepto.valor
                                    indCalcularMc = concepto.indCalcularMc
                                    tipoConcepto = RealmTipoConcepto().apply {
                                        id = concepto.tipoConcepto?.id
                                        codigo = concepto.tipoConcepto?.codigo
                                        descripcion = concepto.tipoConcepto?.descripcion
                                    }
                                    valoresEstrato = realmListOf<RealmValorEstrato>().apply {
                                        val valoresEstratoList =
                                            concepto.valoresEstrato?.map { valorEstrato ->
                                                RealmValorEstrato().apply {
                                                    id = valorEstrato.id
                                                    valor = valorEstrato.valor
                                                    estrato = valorEstrato.estrato
                                                }
                                            }
                                        addAll(valoresEstratoList.orEmpty())
                                    }
                                    tiposUso = realmListOf<RealmTipoUso>().apply {
                                        val tiposUsoList = concepto.tiposUso?.mapNotNull { tipoUso ->
                                            RealmTipoUso().apply {
                                                id = tipoUso.id
                                                activo = tipoUso.activo
                                                codigo = tipoUso.codigo
                                                nombre = tipoUso.nombre
                                                descripcion = tipoUso.descripcion
                                                valor = tipoUso.valor
                                                valoresEstrato = realmListOf<RealmValorEstrato>().apply {
                                                    val veList = tipoUso.valoresEstrato?.mapNotNull { ve ->
                                                        RealmValorEstrato().apply {
                                                            id = ve.id
                                                            valor = ve.valor
                                                            estrato = ve.estrato
                                                        }
                                                    }
                                                    addAll(veList.orEmpty())
                                                }
                                            }
                                        }
                                        addAll(tiposUsoList.orEmpty())
                                    }
                                }
                            }
                            addAll(conceptosList.orEmpty())
                        }
                    }
                }
                addAll(tarifasList.orEmpty())
            }
            val parametrosEmpresaData = data.config?.parametrosEmpresa?.let {
                RealmParametrosEmpresa().apply {
                    consuBasico = it.consuBasico
                    diasVencida = it.diasVencida
                    periodosInm = it.periodosInm
                    periodosVig = it.periodosVig
                    periodosFact = it.periodosFact
                    consuSuntuario = it.consuSuntuario
                    consuComplementario = it.consuComplementario
                    limiteReinicio = it.limiteReinicio
                }
            }
            val employeeRouteConfig = RealmEmployeeRouteConfig().apply {
                id = data.config?.empresa?.id ?: 0
                this.personId = personId
                config = RealmConfig().apply {
                    empresa = empresaData
                    tipoUso = tipoUsoData
                    estadosMedidor = estadosMedidorData
                    estadosFactura = estadosFacturaData
                    tarifasEmpresa = tarifasEmpresaData
                    parametrosEmpresa = parametrosEmpresaData
                }
            }
            copyToRealm(employeeRouteConfig, updatePolicy = UpdatePolicy.ALL)
        }
    }
}