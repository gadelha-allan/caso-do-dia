package br.gadelha.casododia.domain.jogo

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** O caso do dia é o mesmo para todo mundo: dias desde a data base, módulo o número de casos. */
object CasoDoDia {

    val dataInicial: LocalDate = LocalDate.of(2026, 12, 1)

    fun diasDesdeInicio(hoje: LocalDate, inicio: LocalDate = dataInicial): Long = ChronoUnit.DAYS.between(inicio, hoje)

    fun indice(hoje: LocalDate, totalCasos: Int, inicio: LocalDate = dataInicial): Int {
        require(totalCasos > 0) { "Sem casos para escolher" }
        return Math.floorMod(diasDesdeInicio(hoje, inicio), totalCasos.toLong()).toInt()
    }

    /** Número que aparece na tela e no compartilhamento ("Dia #13"). */
    fun numeroDoDia(hoje: LocalDate, inicio: LocalDate = dataInicial): Long = diasDesdeInicio(hoje, inicio) + 1
}
