package com.example.uniplanner.core.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.uniplanner.core.model.HorarioModel
import com.example.uniplanner.core.model.TareaModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class DailyReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    private val db = FirebaseFirestore.getInstance()

    override suspend fun doWork(): Result {
        return try {
            val diaActual = obtenerDiaSemana()

            // 1. Buscar materias que tocan hoy
            val materiasSnapshot = db.collection("materias").get().await()
            val clasesHoy = materiasSnapshot.toObjects(HorarioModel::class.java)
                .filter { it.dias.contains(diaActual, ignoreCase = true) }

            if (clasesHoy.isNotEmpty()) {
                val resumenClases = clasesHoy.joinToString("\n") { "• ${it.materia} (${it.hora}) - ${it.salon}" }
                NotificationHelper.mostrarNotificacion(
                    context,
                    101,
                    "📚 Clases de hoy ($diaActual)",
                    resumenClases
                )
            }

            // 2. Buscar tareas pendientes
            val tareasSnapshot = db.collection("tareas").get().await()
            val tareas = tareasSnapshot.toObjects(TareaModel::class.java)

            if (tareas.isNotEmpty()) {
                val resumenTareas = tareas.take(3).joinToString("\n") { "• ${it.titulo} (${it.materia})" }
                val extra = if (tareas.size > 3) "\n...y ${tareas.size - 3} pendientes más." else ""
                NotificationHelper.mostrarNotificacion(
                    context,
                    102,
                    "⏰ Tienes ${tareas.size} tarea(s) pendiente(s)",
                    resumenTareas + extra
                )
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun obtenerDiaSemana(): String {
        return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Lunes"
            Calendar.TUESDAY -> "Martes"
            Calendar.WEDNESDAY -> "Miércoles"
            Calendar.THURSDAY -> "Jueves"
            Calendar.FRIDAY -> "Viernes"
            Calendar.SATURDAY -> "Sábado"
            Calendar.SUNDAY -> "Domingo"
            else -> ""
        }
    }
}