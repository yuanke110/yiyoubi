package com.yiyoubi.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.yiyoubi.app.data.local.AppDatabase
import com.yiyoubi.app.data.local.seedDefaultData
import com.yiyoubi.app.ui.navigation.NavGraph
import com.yiyoubi.app.ui.theme.YiyoubiTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("yiyoubi_prefs", Context.MODE_PRIVATE)
        var isDark by mutableStateOf(prefs.getBoolean("dark_mode", false))

        // Init database + seed default data
        val db = AppDatabase.getInstance(applicationContext)
        lifecycleScope.launch {
            seedDefaultData(db.categoryDao(), db.accountDao())
        }

        setContent {
            YiyoubiTheme(darkTheme = isDark) {
                NavGraph(
                    db = db,
                    darkMode = isDark,
                    onDarkModeChange = { dark ->
                        isDark = dark
                        prefs.edit().putBoolean("dark_mode", dark).apply()
                    },
                )
            }
        }
    }
}
