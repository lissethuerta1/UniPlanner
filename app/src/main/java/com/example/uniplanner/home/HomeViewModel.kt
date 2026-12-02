package com.example.uniplanner.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.uniplanner.core.ResponseService
import com.example.uniplanner.core.model.GastoModel
import com.example.uniplanner.core.model.HorarioModel
import com.example.uniplanner.core.model.ProyectResponse
import com.example.uniplanner.core.model.TareaModel
import com.example.uniplanner.core.repository.TareasRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

typealias PerfilMap = Map<String, Any>

class HomeViewModel : ViewModel() {
    private val repository = TareasRepository()
    private val db = FirebaseFirestore.getInstance()

    private val _homeDataState = MutableLiveData<ResponseService<ProyectResponse>>()
    val homeDataState: LiveData<ResponseService<ProyectResponse>> get() = _homeDataState

    private val _userProfileState = MutableLiveData<ResponseService<PerfilMap>>()
    val userProfileState: LiveData<ResponseService<PerfilMap>> get() = _userProfileState

    private val _contadorTareasReales = MutableLiveData<Int>(0)
    val contadorTareasReales: LiveData<Int> get() = _contadorTareasReales

    private val _contadorClasesHoy = MutableLiveData<Int>(0)
    val contadorClasesHoy: LiveData<Int> get() = _contadorClasesHoy

    // --- ESTADOS DE FINANZAS ---
    private val _presupuestoTotal = MutableLiveData<Double>(1000.0)
    val presupuestoTotal: LiveData<Double> get() = _presupuestoTotal

    private val _listaGastos = MutableLiveData<List<GastoModel>>(emptyList())
    val listaGastos: LiveData<List<GastoModel>> get() = _listaGastos

    // --- ESTADOS FREEMIUM Y PLANTILLAS ---
    private val _isPremiumUser = MutableLiveData<Boolean>(false)
    val isPremiumUser: LiveData<Boolean> get() = _isPremiumUser

    private val _temaSeleccionado = MutableLiveData<String>("indigo")
    val temaSeleccionado: LiveData<String> get() = _temaSeleccionado

    val listaPendientesGlobal = mutableListOf<TareaModel>()
    val listaHorarioGlobal = mutableListOf<HorarioModel>()
    val listaCompletadasGlobal = mutableListOf<TareaModel>()
    var datosInicialesCargados = false

    fun actualizarContadorTareas(nuevoTotal: Int) {
        _contadorTareasReales.value = nuevoTotal
    }

    fun calcularClasesDeHoy(diaSemana: String) {
        val clasesHoy = listaHorarioGlobal.filter {
            it.dias.lowercase().contains(diaSemana.lowercase())
        }
        _contadorClasesHoy.value = clasesHoy.size
    }

    fun getUserProfile(uid: String) {
        _userProfileState.value = ResponseService.Loading
        viewModelScope.launch {
            try {
                val document = db.collection("users").document(uid).get().await()
                if (document != null && document.exists()) {
                    _userProfileState.postValue(ResponseService.Success(document.data ?: emptyMap()))
                } else {
                    _userProfileState.postValue(ResponseService.Error("El perfil no existe"))
                }
            } catch (e: Exception) {
                _userProfileState.postValue(ResponseService.Error(e.message ?: "Error al obtener datos"))
            }
        }
    }

    fun getHomeData() {
        _homeDataState.value = ResponseService.Loading

        viewModelScope.launch {
            val result = repository.fetchUniPlannerData()

            listaPendientesGlobal.clear()
            listaCompletadasGlobal.clear()
            listaHorarioGlobal.clear()

            val baseResponseData = if (result is ResponseService.Success) {
                listaPendientesGlobal.addAll(result.data.tareas)
                listaHorarioGlobal.addAll(result.data.horario)
                result.data
            } else {
                ProyectResponse()
            }

            try {
                val tareasSnapshot = db.collection("tareas").get().await()
                for (document in tareasSnapshot.documents) {
                    val tareaFirebase = document.toObject(TareaModel::class.java)
                    if (tareaFirebase != null && !listaPendientesGlobal.any { it.idTarea == tareaFirebase.idTarea }) {
                        listaPendientesGlobal.add(0, tareaFirebase)
                    }
                }
                actualizarContadorTareas(listaPendientesGlobal.size)
            } catch (_: Exception) {
            }

            try {
                val materiasSnapshot = db.collection("materias").get().await()
                for (document in materiasSnapshot.documents) {
                    val materiaFirebase = document.toObject(HorarioModel::class.java)
                    if (materiaFirebase != null && !listaHorarioGlobal.any { it.idClase == materiaFirebase.idClase }) {
                        listaHorarioGlobal.add(materiaFirebase)
                    }
                }
            } catch (_: Exception) {
            }

            val respuestaUnificada = baseResponseData.copy(
                tareas = ArrayList(listaPendientesGlobal),
                horario = ArrayList(listaHorarioGlobal)
            )
            _homeDataState.postValue(ResponseService.Success(respuestaUnificada))
        }
    }

    fun agregarNuevaTarea(titulo: String, materia: String, fecha: String, descripcion: String, priority: String) {
        val idGenerado = (System.currentTimeMillis() / 1000).toString()
        val nuevaTarea = TareaModel(
            idTarea = idGenerado,
            titulo = titulo,
            materia = materia,
            fechaEntrega = fecha,
            descripcion = descripcion,
            priority = priority
        )

        listaPendientesGlobal.add(0, nuevaTarea)
        actualizarContadorTareas(listaPendientesGlobal.size)

        val currentState = _homeDataState.value
        if (currentState is ResponseService.Success) {
            _homeDataState.postValue(ResponseService.Success(currentState.data.copy(tareas = ArrayList(listaPendientesGlobal))))
        }

        db.collection("tareas").document(idGenerado).set(nuevaTarea)
    }

    fun registrarNuevaMateria(nombreMateria: String, hora: String, salon: String, dias: String) {
        val idGenerado = "CLASE_" + (System.currentTimeMillis() / 1000).toString()
        val nuevaMateria = HorarioModel(
            idClase = idGenerado,
            materia = nombreMateria,
            hora = hora,
            salon = salon,
            dias = dias
        )

        listaHorarioGlobal.add(nuevaMateria)

        val currentState = _homeDataState.value
        if (currentState is ResponseService.Success) {
            _homeDataState.postValue(ResponseService.Success(currentState.data.copy(horario = ArrayList(listaHorarioGlobal))))
        }

        db.collection("materias").document(idGenerado).set(nuevaMateria)
    }

    fun eliminarTareaDeFirebase(idTarea: String) {
        db.collection("tareas").document(idTarea)
            .delete()
            .addOnSuccessListener {
                listaPendientesGlobal.removeAll { it.idTarea == idTarea }
                listaCompletadasGlobal.removeAll { it.idTarea == idTarea }
                actualizarContadorTareas(listaPendientesGlobal.size)

                val currentState = _homeDataState.value
                if (currentState is ResponseService.Success) {
                    _homeDataState.postValue(ResponseService.Success(currentState.data.copy(tareas = ArrayList(listaPendientesGlobal))))
                }
            }
    }

    fun eliminarMateriaDeFirebase(idMateria: String) {
        db.collection("materias").document(idMateria)
            .delete()
            .addOnSuccessListener {
                listaHorarioGlobal.removeAll { it.idClase == idMateria }

                val currentState = _homeDataState.value
                if (currentState is ResponseService.Success) {
                    _homeDataState.postValue(ResponseService.Success(currentState.data.copy(horario = ArrayList(listaHorarioGlobal))))
                }
            }
    }

    // --- FUNCIONES DE FINANZAS ---

    fun cargarFinanzas() {
        db.collection("finanzas_config").document("presupuesto_actual")
            .get()
            .addOnSuccessListener { doc ->
                val monto = doc.getDouble("monto") ?: 1000.0
                _presupuestoTotal.value = monto
            }

        db.collection("gastos")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val gastos = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(GastoModel::class.java)?.copy(id = doc.id)
                }
                _listaGastos.value = gastos
            }
    }

    fun actualizarPresupuesto(nuevoPresupuesto: Double) {
        val data = hashMapOf("monto" to nuevoPresupuesto)
        db.collection("finanzas_config").document("presupuesto_actual")
            .set(data)
            .addOnSuccessListener {
                _presupuestoTotal.value = nuevoPresupuesto
            }
    }

    fun registrarGasto(concepto: String, monto: Double, categoria: String, fecha: String) {
        val nuevoGasto = hashMapOf(
            "concepto" to concepto,
            "monto" to monto,
            "categoria" to categoria,
            "fecha" to fecha
        )
        db.collection("gastos").add(nuevoGasto)
    }

    fun eliminarGasto(gastoId: String) {
        if (gastoId.isNotEmpty()) {
            db.collection("gastos").document(gastoId).delete()
        }
    }

    // --- FUNCIONES DE PERFIL Y SEGMENTACIÓN ---

    fun actualizarPerfilCompleto(
        uid: String,
        firstName: String,
        lastName: String,
        rol: String,
        carrera: String,
        telefono: String,
        fechaNacimiento: String,
        onComplete: (Boolean) -> Unit
    ) {
        val datos = hashMapOf<String, Any>(
            "firstName" to firstName,
            "lastName" to lastName,
            "rol" to rol,
            "carrera" to carrera,
            "phone" to telefono,
            "birthDate" to fechaNacimiento
        )

        db.collection("users").document(uid)
            .set(datos, SetOptions.merge())
            .addOnSuccessListener {
                getUserProfile(uid)
                onComplete(true)
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }

    // --- FUNCIONES FREEMIUM Y PLANTILLAS ---

    fun cargarEstadoSuscripcion(uid: String) {
        db.collection("users").document(uid)
            .addSnapshotListener { doc, _ ->
                if (doc != null && doc.exists()) {
                    _isPremiumUser.value = doc.getBoolean("isPremium") ?: false
                    _temaSeleccionado.value = doc.getString("tema") ?: "indigo"
                }
            }
    }

    fun activarSuscripcionPremium(uid: String, metodoPago: String, onComplete: (Boolean) -> Unit) {
        val datos = hashMapOf<String, Any>(
            "isPremium" to true,
            "metodoPago" to metodoPago,
            "planPrecio" to 49
        )
        db.collection("users").document(uid)
            .set(datos, SetOptions.merge())
            .addOnSuccessListener {
                _isPremiumUser.value = true
                onComplete(true)
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }

    fun cancelarPremiumParaDemo(uid: String) {
        val datos = hashMapOf<String, Any>(
            "isPremium" to false,
            "tema" to "indigo"
        )
        db.collection("users").document(uid)
            .set(datos, SetOptions.merge())
            .addOnSuccessListener {
                _isPremiumUser.value = false
                _temaSeleccionado.value = "indigo"
            }
    }

    fun seleccionarPlantilla(uid: String, claveTema: String) {
        val datos = hashMapOf<String, Any>("tema" to claveTema)
        db.collection("users").document(uid)
            .set(datos, SetOptions.merge())
            .addOnSuccessListener {
                _temaSeleccionado.value = claveTema
            }
    }
}