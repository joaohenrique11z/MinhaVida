package com.joao.minhavida

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.joao.minhavida.ui.MainViewModel
import com.joao.minhavida.ui.screens.*
import com.joao.minhavida.ui.theme.LimeAccent
import com.joao.minhavida.ui.theme.MinhaVidaTheme

data class NavTab(val route: String, val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: MainViewModel = viewModel()
            val darkMode by vm.darkMode.collectAsState()
            MinhaVidaTheme(darkTheme = darkMode) {
                MinhaVidaApp(vm)
            }
        }
    }
}

@Composable
fun MinhaVidaApp(vm: MainViewModel) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf("hoje") }

    val signInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        vm.refreshAccount()
    }

    val triggerSignIn = {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope("https://www.googleapis.com/auth/drive"))
            .build()
        val client = GoogleSignIn.getClient(context, gso)
        signInLauncher.launch(client.signInIntent)
    }

    val tabs = listOf(
        NavTab("hoje", "Hoje", Icons.Default.Home),
        NavTab("treino", "Treino", Icons.Default.FitnessCenter),
        NavTab("notas", "Notas", Icons.Default.EditNote),
        NavTab("capturar", "Capturar", Icons.Default.AddCircle),
        NavTab("wishlist", "Wishlist", Icons.Default.ShoppingBag),
        NavTab("agenda", "Agenda", Icons.Default.CalendarToday),
        NavTab("grana", "Grana", Icons.Default.AttachMoney)
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    val isCenter = tab.route == "capturar"
                    NavigationBarItem(
                        selected = currentTab == tab.route,
                        onClick = { currentTab = tab.route },
                        icon = {
                            Icon(
                                tab.icon,
                                contentDescription = tab.label,
                                modifier = if (isCenter) Modifier.padding(0.dp) else Modifier,
                                tint = if (isCenter) LimeAccent else LocalContentColor.current
                            )
                        },
                        label = { Text(tab.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Surface(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                "hoje" -> HojeScreen(vm, onSignInClick = triggerSignIn, onNavigateTab = { currentTab = it })
                "treino" -> TreinoScreen(vm)
                "notas" -> NotasScreen(vm)
                "capturar" -> CapturarScreen(vm)
                "wishlist" -> WishlistScreen(vm)
                "agenda" -> AgendaScreen(vm)
                "grana" -> GranaScreen(vm)
            }
        }
    }
}
