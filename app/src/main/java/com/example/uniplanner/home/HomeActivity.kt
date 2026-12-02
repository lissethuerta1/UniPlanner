package com.example.uniplanner.home

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.uniplanner.R
import com.example.uniplanner.core.notification.DailyReminderWorker
import com.example.uniplanner.databinding.ActivityHomeBinding
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar
import java.util.concurrent.TimeUnit

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private val viewModel: HomeViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            iniciarNotificaciones()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        setupNavigation()
        viewModel.getHomeData()
        verificarPermisoNotificaciones()
        configurarFreemiumYTemas()
    }

    private fun configurarFreemiumYTemas() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            viewModel.cargarEstadoSuscripcion(uid)
        }

        // Mostrar u ocultar banner de publicidad según el plan
        viewModel.isPremiumUser.observe(this) { isPremium ->
            binding.adBannerContainer.visibility = if (isPremium) View.GONE else View.VISIBLE
        }

        // Si toca "Quitar" en el anuncio, lo lleva directo a Cuenta para suscribirse
        binding.btnRemoveAdsBanner.setOnClickListener {
            binding.bottomNavigationView.selectedItemId = R.id.cuentaFragment
        }

        // Aplicar paleta de color de la plantilla seleccionada
        viewModel.temaSeleccionado.observe(this) { tema ->
            when (tema) {
                "kawaii" -> {
                    binding.main.setBackgroundColor(Color.parseColor("#FFF1F2"))
                    binding.bottomNavigationView.setBackgroundColor(Color.parseColor("#FFE4E6"))
                }
                "ejecutivo" -> {
                    binding.main.setBackgroundColor(Color.parseColor("#F1F5F9"))
                    binding.bottomNavigationView.setBackgroundColor(Color.parseColor("#E2E8F0"))
                }
                else -> {
                    binding.main.setBackgroundColor(Color.parseColor("#F8FAFC"))
                    binding.bottomNavigationView.setBackgroundColor(Color.parseColor("#FFFFFF"))
                }
            }
        }
    }

    fun setupNavigation() {
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.navHostFragment) as NavHostFragment
        val navController = navHostFragment.navController
        binding.bottomNavigationView.setupWithNavController(navController)
    }

    private fun verificarPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    iniciarNotificaciones()
                }
                else -> {
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else {
            iniciarNotificaciones()
        }
    }

    private fun iniciarNotificaciones() {
        val workManager = WorkManager.getInstance(applicationContext)

        val pruebaInmediata = OneTimeWorkRequestBuilder<DailyReminderWorker>().build()
        workManager.enqueue(pruebaInmediata)

        val ahora = Calendar.getInstance()
        val objetivo = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 7)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        if (ahora.after(objetivo)) {
            objetivo.add(Calendar.DAY_OF_MONTH, 1)
        }
        val retrasoInicial = objetivo.timeInMillis - ahora.timeInMillis

        val recordatorioDiario = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(retrasoInicial, TimeUnit.MILLISECONDS)
            .build()

        workManager.enqueueUniquePeriodicWork(
            "UniPlannerDailyCRM",
            ExistingPeriodicWorkPolicy.KEEP,
            recordatorioDiario
        )
    }
}