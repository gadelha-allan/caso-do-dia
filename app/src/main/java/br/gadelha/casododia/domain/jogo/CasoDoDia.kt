package br.gadelha.casododia.domain.jogo

import java.time.LocalDate
import java.time.temporal.ChronoUnit

object CasoDoDia {

    val dataInicial: LocalDate = LocalDate.of(2026, 12, 1)

    fun diasDesdeInicio(hoje: LocalDate, inicio: LocalDate = dataInicial): Long = ChronoUnit.DAYS.between(inicio, hoje)

    fun indice(hoje: LocalDate, totalCasos: Int, inicio: LocalDate = dataInicial): Int {
        require(totalCasos > 0) { "Sem casos para escolher" }
        return Math.floorMod(diasDesdeInicio(hoje, inicio), totalCasos.toLong()).toInt()
    }

    fun numeroDoDia(hoje: LocalDate, inicio: LocalDate = dataInicial): Long = diasDesdeInicio(hoje, inicio) + 1
}
