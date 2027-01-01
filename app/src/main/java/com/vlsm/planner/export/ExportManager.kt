package com.vlsm.planner.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.vlsm.planner.R
import com.vlsm.planner.data.VlsmCalculator
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Génération et diffusion des exports du plan VLSM.
 *
 * - PDF : dessiné à la main via [PdfDocument] (aucune dépendance lourde),
 *   en-tête coloré, résumé d'efficacité et tableau structuré paginé.
 * - CSV : encodage UTF-8 avec BOM (compatible Excel), séparateur ';'.
 *
 * i18n : tous les libellés proviennent des ressources de la langue
 * courante ; le PDF reste en A4 paysage LTR (document technique).
 */
object ExportManager {

    // ------------------------------------------------------------------
    // PDF
    // ------------------------------------------------------------------

    private const val PAGE_WIDTH = 842 // A4 paysage en points (72 dpi)
    private const val PAGE_HEIGHT = 595
    private const val MARGIN = 36f

    private val INK = Color.rgb(23, 31, 46)        // bleu nuit du texte
    private val HEADER_BG = Color.rgb(13, 27, 42)  // fond de l'en-tête
    private val ACCENT = Color.rgb(0, 188, 212)    // cyan technologique
    private val ROW_ALT = Color.rgb(240, 247, 250) // lignes alternées
    private val WASTE = Color.rgb(239, 108, 0)     // gaspillage (orange)

    /**
     * Écrit le PDF du plan d'adressage dans l'[uri] fourni par SAF.
     * Retourne le nombre de pages générées, ou lève une [Exception].
     */
    fun exportPdfToUri(context: Context, result: VlsmCalculator.VlsmResult.Success, uri: Uri): Int {
        // Compteur de pages : PdfDocument n'expose pas pageCount.
        var pages = 0
        val document = buildPdfDocument(context, result) { pages++ }
        try {
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Output stream unavailable")
            out.use { document.writeTo(it) }
            return pages
        } finally {
            document.close()
        }
    }

    /** Construit le document PDF complet (en-tête, résumé, tableau paginé).
     *  [onPageStarted] est appelé à chaque page ouverte (comptage). */
    private fun buildPdfDocument(
        context: Context,
        result: VlsmCalculator.VlsmResult.Success,
        onPageStarted: () -> Unit = {}
    ): PdfDocument {
        val document = PdfDocument()
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = INK
            textSize = 10f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        val headerPaint = Paint().apply {
            color = INK
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val monoPaint = Paint(bodyPaint)

        // Textes localisés (langue courante de l'application)
        fun str(id: Int) = context.getString(id)

        // --- Page 1 : bandeau titre -----------------------------------
        var pageNumber = 1
        onPageStarted()
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        )
        var canvas = page.canvas
        // Date au format court de la langue courante. Symboles Locale.US :
        // chiffres 0123456789 garantis même en arabe (motif local conservé).
        val dateFmt = SimpleDateFormat(
            android.text.format.DateFormat.getBestDateTimePattern(
                context.resources.configuration.locale, "ddMMyyyy HHmm"
            ),
            Locale.US
        )
        val date = dateFmt.format(Date())

        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 84f, Paint().apply { color = HEADER_BG })
        canvas.drawText(str(R.string.plan_title), MARGIN, 40f, titlePaint)
        canvas.drawText(
            context.getString(R.string.pdf_header_line, result.baseNetwork, result.baseMask, date),
            MARGIN, 66f,
            titlePaint.apply { textSize = 10f; typeface = Typeface.MONOSPACE }
        )

        // --- Résumé d'efficacité ----------------------------------------
        var y = 116f
        canvas.drawText(str(R.string.pdf_summary_title), MARGIN, y, headerPaint)
        y += 18f
        val s = result.stats
        // Locale.US : 0123456789 + point décimal, dans toutes les langues.
        val efficiency = "%.1f".format(Locale.US, s.efficiencyPercent)
        val summaryLines = listOf(
            context.getString(
                R.string.pdf_summary_capacity, s.totalBlockAddresses, result.baseUsableHosts
            ),
            context.getString(R.string.pdf_summary_requested, s.totalRequestedHosts),
            context.getString(R.string.pdf_summary_allocated, s.totalAllocatedAddresses),
            context.getString(R.string.pdf_summary_efficiency, efficiency),
            s.remainingRange?.let {
                context.getString(R.string.pdf_summary_remaining, it, s.remainingAddresses)
            } ?: str(R.string.pdf_summary_remaining_none)
        )
        for (line in summaryLines) {
            canvas.drawText(line, MARGIN, y, bodyPaint)
            y += 15f
        }
        y += 14f

        // --- En-tête du tableau ------------------------------------------
        val cols = floatArrayOf(
            MARGIN,          // Nom
            MARGIN + 130f,   // Hôtes demandés
            MARGIN + 210f,   // Masque CIDR
            MARGIN + 270f,   // Adresse réseau
            MARGIN + 390f,   // Première IP
            MARGIN + 510f,   // Dernière IP
            MARGIN + 630f,   // Broadcast
            MARGIN + 748f    // Gaspillage
        )
        val headerCellPaint = Paint(headerPaint).apply { textSize = 9f }
        val headerBackground = Paint().apply { color = ACCENT }
        fun drawTableHeader(cy: Float) {
            canvas.drawRect(
                MARGIN - 4, cy - 12, PAGE_WIDTH - MARGIN + 4, cy + 6,
                headerBackground
            )
            val heads = listOf(
                R.string.pdf_col_name, R.string.pdf_col_hosts, R.string.pdf_col_cidr,
                R.string.pdf_col_network, R.string.pdf_col_first, R.string.pdf_col_last,
                R.string.pdf_col_broadcast, R.string.pdf_col_wasted
            ).map { str(it) }
            for (i in heads.indices) {
                canvas.drawText(heads[i], cols[i], cy, headerCellPaint)
            }
        }
        drawTableHeader(y)
        y += 22f

        // --- Lignes des sous-réseaux (pagination manuelle) ---------------
        bodyPaint.textSize = 9f
        for ((index, subnet) in result.subnets.withIndex()) {
            if (y > PAGE_HEIGHT - MARGIN) {
                document.finishPage(page)
                pageNumber++
                onPageStarted()
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = page.canvas
                y = MARGIN + 10f
                drawTableHeader(y)
                y += 22f
            }
            if (index % 2 == 1) {
                canvas.drawRect(
                    MARGIN - 4, y - 10f, PAGE_WIDTH - MARGIN + 4, y + 5f,
                    Paint().apply { color = ROW_ALT }
                )
            }
            val row = listOf(
                subnet.request.name.take(20),
                subnet.request.requiredHosts.toString(),
                "/${subnet.cidrPrefix}",
                subnet.networkAddress,
                subnet.firstUsable,
                subnet.lastUsable,
                subnet.broadcastAddress,
                subnet.wastedAddresses.toString()
            )
            for (i in row.indices) {
                monoPaint.color = if (i == 7 && subnet.wastedAddresses > 0) WASTE else INK
                canvas.drawText(row[i], cols[i], y, monoPaint)
            }
            y += 17f
        }

        // --- Pied de page -------------------------------------------------
        bodyPaint.textSize = 8f
        bodyPaint.color = Color.GRAY
        canvas.drawText(
            context.getString(R.string.pdf_footer),
            MARGIN, PAGE_HEIGHT - 18f, bodyPaint
        )
        document.finishPage(page)
        return document
    }

    // ------------------------------------------------------------------
    // CSV
    // ------------------------------------------------------------------

    /**
     * Construit le contenu CSV du plan (BOM UTF-8 pour Excel,
     * point-virgule comme séparateur, libellés localisés).
     */
    fun buildCsv(context: Context, result: VlsmCalculator.VlsmResult.Success): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // BOM UTF-8 : évite les accents cassés dans Excel
        sb.append(context.getString(R.string.plan_title)).append('\n')
        sb.append(context.getString(R.string.csv_base_network_label)).append(';')
            .append(result.baseNetwork).append('\n')
        sb.append(context.getString(R.string.csv_base_mask_label)).append(';')
            .append(result.baseMask).append('\n')
        val s = result.stats
        sb.append(context.getString(R.string.csv_total_addresses_label)).append(';')
            .append(s.totalBlockAddresses).append('\n')
        sb.append(context.getString(R.string.csv_requested_label)).append(';')
            .append(s.totalRequestedHosts).append('\n')
        sb.append(context.getString(R.string.csv_allocated_label)).append(';')
            .append(s.totalAllocatedAddresses).append('\n')
        sb.append(context.getString(R.string.csv_efficiency_label)).append(';')
            .append("%.2f".format(Locale.US, s.efficiencyPercent))
            .append('\n')
        sb.append(context.getString(R.string.csv_remaining_label)).append(';')
            .append(s.remainingRange ?: context.getString(R.string.csv_remaining_none))
            .append('\n')
        sb.append(context.getString(R.string.csv_remaining_count_label)).append(';')
            .append(s.remainingAddresses).append('\n')
        sb.append('\n')
        val headers = listOf(
            R.string.csv_col_name, R.string.csv_col_requested, R.string.csv_col_usable,
            R.string.csv_col_prefix, R.string.csv_col_mask, R.string.csv_col_network,
            R.string.csv_col_first, R.string.csv_col_last, R.string.csv_col_broadcast,
            R.string.csv_col_block, R.string.csv_col_wasted
        ).joinToString(";") { context.getString(it) }
        sb.append(headers).append('\n')
        for (sn in result.subnets) {
            sb.append(escapeCsv(sn.request.name)).append(';')
            sb.append(sn.request.requiredHosts).append(';')
            sb.append(sn.usableHosts).append(';')
            sb.append('/').append(sn.cidrPrefix).append(';')
            sb.append(sn.maskDotted).append(';')
            sb.append(sn.networkAddress).append(';')
            sb.append(sn.firstUsable).append(';')
            sb.append(sn.lastUsable).append(';')
            sb.append(sn.broadcastAddress).append(';')
            sb.append(sn.blockSize).append(';')
            sb.append(sn.wastedAddresses).append('\n')
        }
        return sb.toString()
    }

    /** Écrit le CSV dans l'[uri] SAF. */
    fun exportCsvToUri(context: Context, result: VlsmCalculator.VlsmResult.Success, uri: Uri) {
        val out = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Output stream unavailable")
        out.use { it.write(buildCsv(context, result).toByteArray(Charsets.UTF_8)) }
    }

    // ------------------------------------------------------------------
    // Partage direct (FileProvider + ACTION_SEND)
    // ------------------------------------------------------------------

    /**
     * Sauvegarde le fichier dans le cache privé, puis renvoie un
     * [Intent] ACTION_SEND prêt à partager via n'importe quelle app.
     */
    fun createShareIntent(context: Context, result: VlsmCalculator.VlsmResult.Success, asPdf: Boolean): Intent {
        val ext = if (asPdf) "pdf" else "csv"
        val mime = if (asPdf) "application/pdf" else "text/csv"
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "plan_vlsm_$stamp.$ext")

        file.outputStream().use { fos ->
            if (asPdf) {
                val doc = buildPdfDocument(context, result)
                try {
                    doc.writeTo(fos)
                } finally {
                    doc.close()
                }
            } else {
                fos.write(buildCsv(context, result).toByteArray(Charsets.UTF_8))
            }
        }

        val uri = FileProvider.getUriForFile(
            context, context.packageName + ".fileprovider", file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(R.string.share_subject, result.baseNetwork)
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /** Échappe une valeur CSV (guillemets si séparateur ou retour ligne). */
    private fun escapeCsv(value: String): String =
        if (value.any { it == ';' || it == '"' || it == '\n' })
            "\"" + value.replace("\"", "\"\"") + "\""
        else value
}
