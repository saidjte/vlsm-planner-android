package com.vlsm.planner.data

/**
 * Découpage du bloc réseau principal en sous-réseaux VLSM.
 *
 * Toute l'arithmétique adresses utilise [ULong] (64 bits non signé) :
 * une adresse IPv4 ne dépasse jamais 2^32, donc aucun risque de
 * dépassement d'entier, même lors des sommes de tailles de blocs.
 */
object VlsmCalculator {

    // ---------------------------------------------------------------------
    // Modèles de résultats
    // ---------------------------------------------------------------------

    /** Un sous-réseau demandé par l'utilisateur, avant tout calcul. */
    data class SubnetRequest(
        val id: Long,
        val name: String,
        val requiredHosts: Int
    )

    /** Un sous-réseau après allocation VLSM. */
    data class AllocatedSubnet(
        val request: SubnetRequest,
        val cidrPrefix: Int,          // nouveau préfixe /xx
        val maskDotted: String,        // 255.255.255.128
        val networkAddress: String,    // 192.168.10.0
        val firstUsable: String,       // 192.168.10.1
        val lastUsable: String,        // 192.168.10.126
        val broadcastAddress: String, // 192.168.10.127
        val blockSize: Long,           // taille du bloc alloué (puissance de 2)
        val usableHosts: Long,         // blockSize - 2
        val wastedAddresses: Long      // adresses utilisables non demandées
    )

    /** Statistiques d'efficacité du plan d'adressage global. */
    data class EfficiencyStats(
        val totalBlockAddresses: Long,  // capacité du réseau de départ
        val totalRequestedHosts: Long,  // somme des hôtes demandés
        val totalAllocatedAddresses: Long, // somme des tailles de blocs
        val efficiencyPercent: Double,  // demandé / alloué * 100
        val remainingRange: String?,    // "192.168.10.200 - 192.168.10.254"
        val remainingAddresses: Long
    )

    /** Une étape pédagogique de la résolution. */
    data class Step(
        val title: String,
        val detail: String
    )

    /**
     * Textes localisés injectés dans [solve] : le moteur reste du Kotlin pur
     * (testable sans Android), la couche UI fournit les traductions.
     */
    class VlsmTexts(
        val invalidCidr: () -> String,
        val notAligned: (prefix: Int, firstValid: String) -> String,
        val noSubnets: () -> String,
        val minOneHost: () -> String,
        val nameRequired: () -> String,
        val overflowTooBig: (name: String, hosts: Int, blockPrefix: Int) -> String,
        val overflowCapacity: (blockAddresses: Long, needed: Long) -> String,
        val step1Title: () -> String,
        val step1Detail: (order: String) -> String,
        val step2Title: () -> String,
        val step2Detail: (blockLines: String) -> String,
        val step2BlockLine: (name: String, hosts: Int, bits: Int, addresses: Long) -> String,
        val step3Title: () -> String,
        val step3Detail: (baseIp: String, lastAllocated: String) -> String
    )

    sealed class VlsmResult {
        /** Calcul réussi : sous-réseaux alloués + statistiques + étapes. */
        data class Success(
            val baseNetwork: String,
            val basePrefix: Int,
            val baseMask: String,
            val baseTotalAddresses: Long,
            val baseUsableHosts: Long,
            val subnets: List<AllocatedSubnet>,
            val stats: EfficiencyStats,
            val steps: List<Step>
        ) : VlsmResult()

        /** Le bloc de départ est trop petit pour tous les sous-réseaux. */
        data class Overflow(
            val message: String,
            val totalNeededAddresses: Long,
            val totalBlockAddresses: Long
        ) : VlsmResult()

        /** Erreur de saisie (adresse, préfixe, sous-réseau invalide…). */
        data class Invalid(val message: String) : VlsmResult()
    }

    // ---------------------------------------------------------------------
    // Analyse de la saisie
    // ---------------------------------------------------------------------

    /**
     * Analyse "192.168.10.0/24" en (adresse ULong, préfixe Int).
     * Retourne null si le format, les octets ou le préfixe sont invalides.
     */
    fun parseCidr(input: String): Pair<ULong, Int>? {
        val trimmed = input.trim()
        val slash = trimmed.lastIndexOf('/')
        if (slash < 1) return null
        val ipPart = trimmed.substring(0, slash)
        val prefixPart = trimmed.substring(slash + 1)
        val prefix = prefixPart.toIntOrNull() ?: return null
        if (prefix < 0 || prefix > 32) return null
        val ip = parseIp(ipPart) ?: return null
        return ip to prefix
    }

    /** Analyse "192.168.10.0" en ULong ; null si un octet sort de 0..255. */
    fun parseIp(text: String): ULong? {
        val parts = text.trim().split('.')
        if (parts.size != 4) return null
        var value = 0uL
        for (part in parts) {
            if (part.isEmpty() || part.length > 3) return null
            if (part.any { !it.isDigit() }) return null
            val octet = part.toIntOrNull() ?: return null
            if (octet < 0 || octet > 255) return null
            value = (value shl 8) or octet.toULong()
        }
        return value
    }

    /** Vrai si l'adresse est bien alignée sur le préfixe (bits hôtes à 0). */
    fun isNetworkAligned(ip: ULong, prefix: Int): Boolean =
        (ip and hostMask(prefix)) == 0uL

    // ---------------------------------------------------------------------
    // Primitives réseau (32 bits, portés par ULong)
    // ---------------------------------------------------------------------

    /** Masque de réseau : bits de gauche à 1. Ex. /24 -> 0xFFFFFF00. */
    fun networkMask(prefix: Int): ULong =
        if (prefix == 0) 0uL else (MASK32 shl (32 - prefix)) and MASK32

    /** Masque d'hôte : bits de droite à 1. Ex. /24 -> 0x000000FF. */
    fun hostMask(prefix: Int): ULong = MASK32 xor networkMask(prefix)

    /** Convertit une adresse ULong en "a.b.c.d". */
    fun formatIp(ip: ULong): String = listOf(
        (ip shr 24) and 0xFFuL,
        (ip shr 16) and 0xFFuL,
        (ip shr 8) and 0xFFuL,
        ip and 0xFFuL
    ).joinToString(".") { it.toString() }

    /** Convertit un masque ULong en "255.255.255.0". */
    fun formatMask(mask: ULong): String = formatIp(mask)

    // ---------------------------------------------------------------------
    // Algorithme VLSM
    // ---------------------------------------------------------------------

    /**
     * Exécute le plan d'adressage complet.
     *
     * 1. Tri des sous-réseaux par hôtes requis décroissants,
     * 2. choix du plus petit bloc capable d'héberger hôtes + 2,
     * 3. attribution séquentielle à partir de l'adresse de base,
     * 4. contrôle de dépassement au fur et à mesure.
     *
     * [texts] fournit les messages localisés (erreurs, étapes).
     */
    fun solve(
        baseNetwork: String,
        requests: List<SubnetRequest>,
        texts: VlsmTexts
    ): VlsmResult {
        // --- Validation du réseau de départ -----------------------------
        val parsed = parseCidr(baseNetwork)
            ?: return VlsmResult.Invalid(texts.invalidCidr())
        val (baseIp, basePrefix) = parsed
        if (!isNetworkAligned(baseIp, basePrefix)) {
            return VlsmResult.Invalid(
                texts.notAligned(
                    basePrefix,
                    formatIp(baseIp and networkMask(basePrefix)) + "/" + basePrefix
                )
            )
        }

        if (requests.isEmpty()) {
            return VlsmResult.Invalid(texts.noSubnets())
        }
        if (requests.any { it.requiredHosts <= 0 }) {
            return VlsmResult.Invalid(texts.minOneHost())
        }
        if (requests.any { it.name.isBlank() }) {
            return VlsmResult.Invalid(texts.nameRequired())
        }

        val blockSizeTotal = 1uL shl (32 - basePrefix) // capacité du bloc

        // --- Étape 1 : tri décroissant ----------------------------------
        val sorted = requests.sortedByDescending { it.requiredHosts }

        val steps = mutableListOf<Step>()
        steps += Step(
            texts.step1Title(),
            texts.step1Detail(
                sorted.joinToString(" → ") { "${it.name} (${it.requiredHosts})" }
            )
        )

        // --- Étape 2 : calcul des blocs ----------------------------------
        val blockAnalysis = sorted.map { req ->
            val hostBits = requiredHostBits(req.requiredHosts)
            // Le préfixe VLSM ne peut pas sortir du bloc de départ
            if (basePrefix + hostBits > 32) {
                return VlsmResult.Overflow(
                    texts.overflowTooBig(req.name, req.requiredHosts, 32 - hostBits),
                    totalNeededAddresses = sorted
                        .sumOf { it.requiredHosts.toULong() + 2uL }.toLong(),
                    totalBlockAddresses = blockSizeTotal.toLong()
                )
            }
            req to hostBits
        }
        steps += Step(
            texts.step2Title(),
            texts.step2Detail(
                blockAnalysis.joinToString(" • ") { (req, bits) ->
                    texts.step2BlockLine(
                        req.name, req.requiredHosts, bits, (1uL shl bits).toLong()
                    )
                }
            )
        )

        // --- Étape 3 : attribution séquentielle --------------------------
        val allocations = mutableListOf<AllocatedSubnet>()
        var cursor = baseIp
        val limit = baseIp + blockSizeTotal // première adresse hors bloc

        for ((req, hostBits) in blockAnalysis) {
            val size = 1uL shl hostBits
            val prefix = 32 - hostBits
            val mask = networkMask(prefix)
            val network = cursor
            val broadcast = network + size - 1uL

            if (broadcast >= limit) {
                val needed = sorted.sumOf { it.requiredHosts.toULong() + 2uL }
                return VlsmResult.Overflow(
                    texts.overflowCapacity(blockSizeTotal.toLong(), needed.toLong()),
                    totalNeededAddresses = needed.toLong(),
                    totalBlockAddresses = blockSizeTotal.toLong()
                )
            }

            allocations += AllocatedSubnet(
                request = req,
                cidrPrefix = prefix,
                maskDotted = formatMask(mask),
                networkAddress = formatIp(network),
                firstUsable = formatIp(network + 1uL),
                lastUsable = formatIp(broadcast - 1uL),
                broadcastAddress = formatIp(broadcast),
                blockSize = size.toLong(),
                usableHosts = (size - 2uL).toLong(),
                wastedAddresses = ((size - 2uL) - req.requiredHosts.toULong()).toLong()
            )
            cursor = broadcast + 1uL
        }
        steps += Step(
            texts.step3Title(),
            texts.step3Detail(formatIp(baseIp), formatIp(cursor - 1uL))
        )

        // --- Statistiques d'efficacité ----------------------------------
        val totalRequested = sorted.sumOf { it.requiredHosts.toULong() }
        val totalAllocated = allocations.sumOf { it.blockSize.toULong() }
        val efficiency = if (totalAllocated == 0uL) 0.0
        else (totalRequested.toDouble() / totalAllocated.toDouble()) * 100.0

        val remainingStart = cursor
        val remainingCount = limit - cursor
        val remainingRange = if (remainingCount == 0uL) null
        else formatIp(remainingStart) + " – " + formatIp(limit - 1uL)

        val stats = EfficiencyStats(
            totalBlockAddresses = blockSizeTotal.toLong(),
            totalRequestedHosts = totalRequested.toLong(),
            totalAllocatedAddresses = totalAllocated.toLong(),
            efficiencyPercent = efficiency,
            remainingRange = remainingRange,
            remainingAddresses = remainingCount.toLong()
        )

        return VlsmResult.Success(
            baseNetwork = formatIp(baseIp) + "/" + basePrefix,
            basePrefix = basePrefix,
            baseMask = formatMask(networkMask(basePrefix)),
            baseTotalAddresses = blockSizeTotal.toLong(),
            baseUsableHosts = (blockSizeTotal - 2uL).coerceAtLeast(0uL).toLong(),
            subnets = allocations,
            stats = stats,
            steps = steps
        )
    }

    /**
     * Plus petit n tel que 2^n >= hosts + 2.
     * Ex. 62 hôtes -> 62 + 2 = 64 = 2^6 -> n = 6 (/26).
     */
    fun requiredHostBits(hosts: Int): Int {
        require(hosts > 0) { "hosts must be positive" }
        var needed = hosts.toLong() + 2
        var bits = 0
        while ((1L shl bits) < needed) bits++
        return bits
    }

    /** 0xFFFFFFFF sur 64 bits, pour borner toute manipulation IPv4. */
    private val MASK32 = 0xFFFF_FFFFuL
}
