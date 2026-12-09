package br.malhaviva.feature.trains

/** Grupos dos demais ramais no mapa: um por ramal da paleta, mais um de reserva. */
internal const val FALLBACK_GROUP = "FALLBACK"

/** Um grupo por ramal da paleta, mais um de reserva para corredor sem entrada na tabela. */
internal fun branchGroups(): List<String> = RamalPalettes.all.map { it.corridor } + FALLBACK_GROUP

internal fun groupOf(corridor: String): String = if (RamalPalettes.of(corridor) != null) corridor else FALLBACK_GROUP

internal fun groupColor(group: String): String =
    if (group == FALLBACK_GROUP) RamalPalettes.FALLBACK_MUTED else RamalPalettes.lineColor(group)

internal fun linesId(group: String) = "mv-branch-lines-$group"

internal fun stationsId(group: String) = "mv-branch-stations-$group"

internal fun namesId(group: String) = "mv-branch-station-names-$group"
