package com.example.pr3_kotlin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SolarProfitCalculator()
        }
    }
}

@Composable
fun SolarProfitCalculator() {
    var pc by remember { mutableStateOf("") }
    var sigma1 by remember { mutableStateOf("") }
    var sigma2 by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var delta by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NumberInputField(pc, { pc = it }, "Pc (MW)")
        NumberInputField(sigma1, { sigma1 = it }, "σ (до вдосконалення, MW)")
        NumberInputField(sigma2, { sigma2 = it }, "σ (після вдосконалення, MW)")
        NumberInputField(price, { price = it }, "Ціна B (грн/кВт·год)")
        NumberInputField(delta, { delta = it }, "δ (%)")

        Button(
            onClick = {
                try {
                    val pcVal = pc.toDouble()
                    val sigma1Val = sigma1.toDouble()
                    val sigma2Val = sigma2.toDouble()
                    val priceVal = price.toDouble()
                    val deltaVal = delta.toDouble()

                    val res1 = computeProfit(pcVal, sigma1Val, priceVal, deltaVal)
                    val res2 = computeProfit(pcVal, sigma2Val, priceVal, deltaVal)

                    val sb = StringBuilder()
                    sb.append("Результати:\n\n")
                    sb.append("До вдосконалення (σ = %.3f MW):\n".format(sigma1Val))
                    sb.append("  Частка без небалансів: %.2f%%\n".format(res1.fraction * 100))
                    sb.append("  Доход (грн): %.0f\n".format(res1.revenue))
                    sb.append("  Штраф (грн): %.0f\n".format(res1.penalty))
                    sb.append("  Чистий прибуток (грн): %.0f\n\n".format(res1.net))

                    sb.append("Після вдосконалення (σ = %.3f MW):\n".format(sigma2Val))
                    sb.append("  Частка без небалансів: %.2f%%\n".format(res2.fraction * 100))
                    sb.append("  Доход (грн): %.1f\n".format(res2.revenue))
                    sb.append("  Штраф (грн): %.1f\n".format(res2.penalty))
                    sb.append("  Чистий прибуток (грн): %.1f\n".format(res2.net))

                    resultText = sb.toString()
                } catch (e: Exception) {
                    resultText = "Помилка вводу: переконайтесь, що всі поля заповнені числами."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Розрахувати")
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(resultText)
    }
}

@Composable
fun NumberInputField(value: String, onValueChange: (String) -> Unit, label: String) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}

data class ProfitResult(
    val fraction: Double,
    val revenue: Double,
    val penalty: Double,
    val net: Double
)

fun computeProfit(pcMw: Double, sigma: Double, priceGrnPerKWh: Double, deltaPercent: Double): ProfitResult {
    val lower = pcMw * (1.0 - deltaPercent / 100.0)
    val upper = pcMw * (1.0 + deltaPercent / 100.0)
    val fraction = normalCdf(upper, pcMw, sigma) - normalCdf(lower, pcMw, sigma)

    val dailyEnergyMWh = pcMw * 24.0
    val goodEnergyMWh = dailyEnergyMWh * fraction
    val badEnergyMWh = dailyEnergyMWh * (1.0 - fraction)

    val goodKWh = goodEnergyMWh * 1000.0
    val badKWh = badEnergyMWh * 1000.0

    val revenue = goodKWh * priceGrnPerKWh
    val penalty = badKWh * priceGrnPerKWh

    val net = revenue - penalty
    return ProfitResult(fraction, revenue, penalty, net)
}

fun normalCdf(x: Double, mean: Double, sigma: Double): Double {
    if (sigma <= 0.0) return if (x < mean) 0.0 else 1.0
    val z = (x - mean) / (sigma * sqrt(2.0))
    return 0.5 * (1.0 + erf(z))
}

fun erf(z: Double): Double {
    val t = 1.0 / (1.0 + 0.3275911 * abs(z))
    val a1 = 0.254829592
    val a2 = -0.284496736
    val a3 = 1.421413741
    val a4 = -1.453152027
    val a5 = 1.061405429
    val sign = if (z >= 0) 1.0 else -1.0
    val y = 1.0 - (((((a5 * t + a4) * t + a3) * t + a2) * t + a1) * t * exp(-z * z))
    return sign * y
}
