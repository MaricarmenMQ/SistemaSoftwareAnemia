package pe.edu.unap.tamizajeanemia.ui.introduccion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class Pagina(val icono: ImageVector, val titulo: String, val puntos: List<String>)

private val PAGINAS = listOf(
    Pagina(
        Icons.Filled.Favorite,
        "Tamizaje de anemia sin pinchar",
        listOf(
            "Estima, con fotos de la conjuntiva, la palma y la uña, si un niño de 6 a 59 meses tiene palidez compatible con anemia.",
            "Funciona sin internet: los datos y las fotos se quedan en este celular.",
            "Es una herramienta de apoyo: prioriza a quién medir la hemoglobina. No reemplaza el diagnóstico.",
        ),
    ),
    Pagina(
        Icons.Filled.PlayArrow,
        "Cómo funciona",
        listOf(
            "1. Registre al niño con un código (sin nombres) y confirme el consentimiento.",
            "2. Tome las tres fotos siguiendo la guía ilustrada de cada una.",
            "3. Vea la estimación por imágenes y, si ingresa la hemoglobina, la severidad corregida por altitud.",
        ),
    ),
    Pagina(
        Icons.Filled.Lock,
        "Protocolo y privacidad",
        listOf(
            "Solo se registra con consentimiento informado firmado y sin criterios de exclusión.",
            "Nunca se fotografía el rostro: solo el párpado, la palma y la uña.",
            "Los datos se exportan con códigos anónimos para el estudio del semillero.",
        ),
    ),
)

/** Introducción de tres páginas que se muestra en la primera apertura (y desde Ajustes). */
@Composable
fun PantallaIntroduccion(onTerminar: () -> Unit) {
    val estado = rememberPagerState { PAGINAS.size }
    val alcance = rememberCoroutineScope()
    val ultima = estado.currentPage == PAGINAS.lastIndex
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (!ultima) TextButton(onClick = onTerminar) { Text("Omitir") }
            }
            HorizontalPager(estado, Modifier.weight(1f)) { i ->
                val p = PAGINAS[i]
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(112.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(p.icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(p.titulo, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    p.puntos.forEach {
                        Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
                repeat(PAGINAS.size) { i ->
                    Box(
                        Modifier.padding(4.dp).size(if (i == estado.currentPage) 10.dp else 8.dp).clip(CircleShape)
                            .background(
                                if (i == estado.currentPage) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                            ),
                    )
                }
            }
            Button(
                onClick = { if (ultima) onTerminar() else alcance.launch { estado.animateScrollToPage(estado.currentPage + 1) } },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (ultima) "Empezar" else "Siguiente") }
            Spacer(Modifier.width(1.dp))
        }
    }
}
