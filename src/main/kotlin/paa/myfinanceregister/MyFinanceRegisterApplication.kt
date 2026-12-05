package paa.myfinanceregister

import com.vaadin.flow.component.dependency.StyleSheet
import com.vaadin.flow.component.page.AppShellConfigurator
import com.vaadin.flow.server.PWA
import com.vaadin.flow.theme.aura.Aura
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
@PWA(
    name = "My Finance Register",
    shortName = "My Finance",
    description = "Controle suas finanças pessoais",
    iconPath = "images/logo-192x192.png",
    offlinePath = "offline.html",
    themeColor = "#087F83"
)
@StyleSheet(Aura.STYLESHEET)
@StyleSheet("styles.css")
class MyFinanceRegisterApplication : AppShellConfigurator

fun main(args: Array<String>) {
    runApplication<MyFinanceRegisterApplication>(*args)
}
