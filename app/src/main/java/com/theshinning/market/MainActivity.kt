package com.theshinning.market

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalLayoutDirection
import com.theshinning.market.data.*
import com.theshinning.market.ui.*
import com.theshinning.market.ui.screens.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(11, 12, 38)
        window.navigationBarColor = android.graphics.Color.rgb(11, 12, 38)
        setContent {
            val settings = remember { MarketSettings(applicationContext) }
            val language = settings.language
            CompositionLocalProvider(
                LocalMarketSettings provides settings,
                LocalLayoutDirection provides (if (language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl)
            ) {
                ShinningTheme {
                    val repo = remember { MarketRepository(applicationContext) }
                    var chosenRole by remember { mutableStateOf<Role?>(null) }
                    // Refresh from PostgreSQL while the app is open. Room remains read-only when offline.
                    LaunchedEffect(repo, repo.session) {
                        if (repo.cloudEnabled && repo.session != null) {
                            while (true) {
                                repo.refreshCloudAsync()
                                delay(7_500)
                            }
                        }
                    }
                    if (language.isBlank()) {
                        LanguageIntro { settings.updateLanguage(it) }
                    } else {
                        val account = repo.me
                        NavigationLoading("${account?.role}:${chosenRole ?: "welcome"}") {
                            if (account == null) {
                                if (chosenRole == null) RoleWelcome { chosenRole = it }
                                else AuthScreen(chosenRole!!, repo, onBack = { chosenRole = null })
                            } else when (account.role) {
                                Role.CUSTOMER -> CustomerArea(repo, account) { repo.signOut(); chosenRole = null }
                                Role.SELLER -> SellerArea(repo, account) { repo.signOut(); chosenRole = null }
                                Role.ADMIN -> AdminArea(repo, account) { repo.signOut(); chosenRole = null }
                            }
                        }
                    }
                }
            }
        }
    }
}
