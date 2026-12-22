package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.MockAccount
import com.example.ui.theme.BarriStockTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Tall screen so LazyColumn composes every item.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h4000dp")
class AccountScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private var logouts = 0

    private fun show() {
        logouts = 0
        rule.setContent { BarriStockTheme { AccountScreen(onLogout = { logouts++ }) } }
    }

    @Test
    fun `shows welcome user business and both plans`() {
        show()
        val info = MockAccount.info
        rule.onNodeWithText("¡Bienvenido, ${info.userName.substringBefore(' ')}!").assertIsDisplayed()
        rule.onNodeWithText(info.userName).assertIsDisplayed()
        rule.onNodeWithText(info.businessName).assertIsDisplayed()
        rule.onNodeWithTag("plan_free_card").assertIsDisplayed()
        rule.onNodeWithTag("plan_premium_card").assertIsDisplayed()
        rule.onNodeWithText("Plan actual").assertIsDisplayed() // only the free plan is current
        rule.onNodeWithText("Exportar reportes completos a Excel").assertExists()
        rule.onNodeWithText("Respaldo en la nube").assertExists()
        rule.onNodeWithText("Sincronización automática del histórico").assertExists()
        rule.onNodeWithText("Historial de reportes ilimitado").assertExists()
    }

    @Test
    fun `logout asks for confirmation before calling back`() {
        show()
        rule.onNodeWithTag("account_logout_button").performClick()
        assertEquals(0, logouts)
        rule.onNodeWithTag("account_logout_confirm").performClick()
        assertEquals(1, logouts)
    }

    @Test
    fun `cancelling logout does nothing`() {
        show()
        rule.onNodeWithTag("account_logout_button").performClick()
        rule.onNodeWithText("Cancelar").performClick()
        assertEquals(0, logouts)
    }

    @Test
    fun `upgrade button only shows a coming soon notice`() {
        show()
        rule.onNodeWithTag("plan_upgrade_button").performClick()
        rule.onNodeWithText("Las suscripciones estarán disponibles próximamente.").assertIsDisplayed()
    }
}
