package com.example.uniplanner.home.cuenta

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.uniplanner.core.ResponseService
import com.example.uniplanner.core.notification.NotificationHelper
import com.example.uniplanner.databinding.FragmentCuentaBinding
import com.example.uniplanner.home.HomeViewModel
import com.example.uniplanner.onboarding.MainActivity
import com.google.firebase.auth.FirebaseAuth

class CuentaFragment : Fragment() {
    private var _binding: FragmentCuentaBinding? = null
    private val binding get() = _binding!!
    private lateinit var auth: FirebaseAuth
    private val viewModel: HomeViewModel by activityViewModels()

    private var firstNameActual = ""
    private var lastNameActual = ""
    private var rolActual = "Alumno"
    private var carreraActual = ""
    private var telefonoActual = ""
    private var fechaActual = ""
    private var esUsuarioPremium = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCuentaBinding.inflate(inflater, container, false)
        auth = FirebaseAuth.getInstance()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val currentUser = auth.currentUser

        currentUser?.let { user ->
            binding.tvProfileEmail.text = user.email
            viewModel.getUserProfile(user.uid)
        }

        viewModel.userProfileState.observe(viewLifecycleOwner) { estado ->
            when (estado) {
                is ResponseService.Loading -> {
                    binding.tvProfileName.text = "Cargando..."
                }
                is ResponseService.Success -> {
                    val datosUsuario = estado.data

                    firstNameActual = datosUsuario["firstName"] as? String ?: ""
                    lastNameActual = datosUsuario["lastName"] as? String ?: ""
                    rolActual = datosUsuario["rol"] as? String ?: "Alumno"
                    carreraActual = datosUsuario["carrera"] as? String ?: ""
                    telefonoActual = datosUsuario["phone"] as? String ?: ""
                    fechaActual = datosUsuario["birthDate"] as? String ?: ""

                    if (firstNameActual.isNotEmpty() || lastNameActual.isNotEmpty()) {
                        binding.tvProfileName.text = "$firstNameActual $lastNameActual".trim()
                    } else {
                        binding.tvProfileName.text = "Alumno UniPlanner"
                    }

                    binding.tvProfileRol.text = rolActual
                    binding.tvProfileCarrera.text = carreraActual.ifEmpty { "No registrada" }
                    binding.tvProfilePhone.text = telefonoActual.ifEmpty { "No registrado" }
                    binding.tvProfileBirthDate.text = fechaActual.ifEmpty { "-- / -- / ----" }
                }
                is ResponseService.Error -> {
                    binding.tvProfileName.text = "Alumno UniPlanner"
                    Toast.makeText(requireContext(), estado.error, Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Observar estado Freemium / Premium en vivo
        viewModel.isPremiumUser.observe(viewLifecycleOwner) { isPremium ->
            esUsuarioPremium = isPremium
            if (isPremium) {
                binding.tvProfilePlan.text = "👑 Plan Premium Activo"
                binding.tvDescripcionPlan.text = "Suscripción activa ($49 MXN/mes). Anuncios eliminados y plantillas desbloqueadas."
                binding.btnUpgradePremium.text = "Plan Premium Activo (Volver a Free para demo)"
                binding.btnTemaKawaii.text = "🌸 Pastel\nKawaii"
                binding.btnTemaEjecutivo.text = "💼 Modo\nEjecutivo"
            } else {
                binding.tvProfilePlan.text = "Plan Gratuito"
                binding.tvDescripcionPlan.text = "Elimina los anuncios y desbloquea paletas exclusivas por $49 MXN/mes."
                binding.btnUpgradePremium.text = "Mejorar a Premium ($49 MXN/mes)"
                binding.btnTemaKawaii.text = "🔒 Pastel\nKawaii"
                binding.btnTemaEjecutivo.text = "🔒 Modo\nEjecutivo"
            }
        }

        // Sincronizar color del header del perfil con la plantilla elegida
        viewModel.temaSeleccionado.observe(viewLifecycleOwner) { tema ->
            val colorHeader = when (tema) {
                "kawaii" -> "#F472B6"
                "ejecutivo" -> "#1E293B"
                else -> "#6366F1"
            }
            binding.profileBackgroundHeader.setBackgroundColor(Color.parseColor(colorHeader))
        }

        // Botón Suscripción / Pasarela Simulada
        binding.btnUpgradePremium.setOnClickListener {
            val uid = auth.currentUser?.uid ?: return@setOnClickListener
            if (esUsuarioPremium) {
                viewModel.cancelarPremiumParaDemo(uid)
                Toast.makeText(requireContext(), "Regresaste al Plan Gratuito (anuncios activados)", Toast.LENGTH_SHORT).show()
            } else {
                mostrarPasarelaPagoSimulada(uid)
            }
        }

        // Botones del Catálogo de 3 Plantillas
        binding.btnTemaIndigo.setOnClickListener {
            val uid = auth.currentUser?.uid ?: return@setOnClickListener
            viewModel.seleccionarPlantilla(uid, "indigo")
            Toast.makeText(requireContext(), "Plantilla Índigo aplicada", Toast.LENGTH_SHORT).show()
        }

        binding.btnTemaKawaii.setOnClickListener {
            val uid = auth.currentUser?.uid ?: return@setOnClickListener
            if (esUsuarioPremium) {
                viewModel.seleccionarPlantilla(uid, "kawaii")
                Toast.makeText(requireContext(), "Plantilla Pastel Kawaii aplicada 🌸", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Plantilla exclusiva Premium. Suscríbete para desbloquear.", Toast.LENGTH_SHORT).show()
                mostrarPasarelaPagoSimulada(uid)
            }
        }

        binding.btnTemaEjecutivo.setOnClickListener {
            val uid = auth.currentUser?.uid ?: return@setOnClickListener
            if (esUsuarioPremium) {
                viewModel.seleccionarPlantilla(uid, "ejecutivo")
                Toast.makeText(requireContext(), "Plantilla Modo Ejecutivo aplicada 💼", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Plantilla exclusiva Premium. Suscríbete para desbloquear.", Toast.LENGTH_SHORT).show()
                mostrarPasarelaPagoSimulada(uid)
            }
        }

        // Botón Editar Perfil
        binding.btnEditProfile.setOnClickListener {
            mostrarDialogoEditarPerfil()
        }

        // Botón Cerrar Sesión
        binding.btnLogout.setOnClickListener {
            auth.signOut()
            val intent = Intent(requireContext(), MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            activity?.finish()
        }
    }

    private fun mostrarPasarelaPagoSimulada(uid: String) {
        val metodos = arrayOf(
            "💳 Tarjeta de Crédito / Débito",
            "📱 Google Pay",
            "🏪 OXXO Pay (Referencia en efectivo)"
        )
        var seleccionado = 0

        AlertDialog.Builder(requireContext())
            .setTitle("UniPlanner Premium • $49 MXN/mes")
            .setSingleChoiceItems(metodos, 0) { _, which ->
                seleccionado = which
            }
            .setPositiveButton("Confirmar Pago ($49)") { _, _ ->
                val metodoElegido = metodos[seleccionado]
                viewModel.activarSuscripcionPremium(uid, metodoElegido) { exito ->
                    if (exito) {
                        Toast.makeText(requireContext(), "¡Suscripción activada con $metodoElegido!", Toast.LENGTH_LONG).show()
                        NotificationHelper.mostrarNotificacion(
                            requireContext(),
                            999,
                            "👑 ¡Bienvenido a UniPlanner Premium!",
                            "Tu suscripción de $49 MXN/mes está activa. Disfruta la app sin anuncios y con todas las plantillas."
                        )
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarDialogoEditarPerfil() {
        val uid = auth.currentUser?.uid ?: return
        val context = requireContext()

        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 32, 56, 16)
        }

        val etFirstName = EditText(context).apply {
            hint = "Nombre(s)"
            setText(firstNameActual)
        }

        val etLastName = EditText(context).apply {
            hint = "Apellido(s)"
            setText(lastNameActual)
        }

        val tvRolLabel = TextView(context).apply {
            text = "Rol Institucional:"
            setPadding(0, 24, 0, 8)
        }
        val roles = listOf("Alumno", "Profesor", "Administrativo")
        val spRol = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, roles)
            val idx = roles.indexOfFirst { it.equals(rolActual, ignoreCase = true) }
            if (idx >= 0) setSelection(idx)
        }

        val etCarrera = EditText(context).apply {
            hint = "Carrera / Facultad (ej. Informática - FCA)"
            setText(carreraActual)
        }

        val etTelefono = EditText(context).apply {
            hint = "Teléfono de contacto"
            setText(telefonoActual)
        }

        val etFecha = EditText(context).apply {
            hint = "Fecha de nacimiento (DD/MM/AAAA)"
            setText(fechaActual)
        }

        layout.addView(etFirstName)
        layout.addView(etLastName)
        layout.addView(tvRolLabel)
        layout.addView(spRol)
        layout.addView(etCarrera)
        layout.addView(etTelefono)
        layout.addView(etFecha)

        AlertDialog.Builder(context)
            .setTitle("Editar Información del Perfil")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                val nuevoNombre = etFirstName.text.toString().trim()
                val nuevoApellido = etLastName.text.toString().trim()
                val nuevoRol = spRol.selectedItem.toString()
                val nuevaCarrera = etCarrera.text.toString().trim()
                val nuevoTelefono = etTelefono.text.toString().trim()
                val nuevaFecha = etFecha.text.toString().trim()

                viewModel.actualizarPerfilCompleto(
                    uid = uid,
                    firstName = nuevoNombre,
                    lastName = nuevoApellido,
                    rol = nuevoRol,
                    carrera = nuevaCarrera,
                    telefono = nuevoTelefono,
                    fechaNacimiento = nuevaFecha
                ) { exito ->
                    if (exito) {
                        Toast.makeText(context, "Perfil actualizado", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Error al guardar", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}