package com.example.system

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.Squad
import com.example.data.model.SquadMember
import com.example.data.model.SquadProposal
import com.example.data.model.UserProfile
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    fun buildTextSummary(
        profile: UserProfile,
        squad: Squad?,
        members: List<SquadMember>,
        proposals: List<SquadProposal>
    ): String {
        val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
        val avgThisWeek = if (profile.weeklyScreenMinutes.isNotEmpty()) {
            profile.weeklyScreenMinutes.average().toInt()
        } else {
            profile.todayScreenMinutes.toInt()
        }
        val baseline = profile.baselineScreenMinutes.toInt().coerceAtLeast(1)
        val improvementPct = (((baseline - avgThisWeek).toFloat() / baseline) * 100f).toInt()

        val sb = StringBuilder()
        sb.appendLine("*DetoxQuest Weekly Accountability Report* ($dateStr)")
        sb.appendLine("Player: ${profile.username} | Points: ${profile.points} pts | Streak: ${profile.streakDays} days")
        sb.appendLine("Baseline Screen Time: ${baseline}m/day -> Weekly Avg: ${avgThisWeek}m/day (${if (improvementPct >= 0) "+$improvementPct% improved" else "${improvementPct}% vs baseline"})")
        if (squad != null) {
            sb.appendLine("")
            sb.appendLine("*Squad:* ${squad.name} (Cycle #${squad.cycleNumber}, ${squad.weeklyPoints} weekly pts)")
            val leader = members.firstOrNull { it.userId == squad.leaderUid }
            if (leader != null) {
                sb.appendLine("Current Leader: ${leader.username} (${leader.weeklyPoints} weekly pts)")
            }
        }
        sb.appendLine("")
        sb.appendLine("*Votes & Appeal Outcomes (${proposals.size} total):*")
        if (proposals.isEmpty()) {
            sb.appendLine("- No votes or appeals recorded this cycle.")
        } else {
            proposals.take(8).forEach { p ->
                sb.appendLine("- [${p.status}] ${p.title} (${p.approveUids.size} Yes / ${p.rejectUids.size} No)")
            }
        }
        sb.appendLine("")
        sb.append("Sent via DetoxQuest")
        return sb.toString()
    }

    fun shareToWhatsAppOrChooser(
        context: Context,
        profile: UserProfile,
        squad: Squad?,
        members: List<SquadMember>,
        proposals: List<SquadProposal>
    ) {
        val text = buildTextSummary(profile, squad, members, proposals)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "DetoxQuest Weekly Report - ${profile.username}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val whatsappIntent = Intent(sendIntent).apply {
            setPackage("com.whatsapp")
        }
        val pm = context.packageManager
        if (whatsappIntent.resolveActivity(pm) != null) {
            whatsappIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(whatsappIntent)
        } else {
            val chooser = Intent.createChooser(sendIntent, "Share Weekly Detox Report").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun exportAndSharePdf(
        context: Context,
        profile: UserProfile,
        squad: Squad?,
        members: List<SquadMember>,
        proposals: List<SquadProposal>
    ): Result<File> {
        return try {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val bgPaint = Paint().apply { color = Color.parseColor("#0B0F19") }
            canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

            val titlePaint = Paint().apply {
                color = Color.parseColor("#10B981")
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint().apply {
                color = Color.parseColor("#C084FC")
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#F8FAFC")
                textSize = 12f
            }
            val mutedPaint = Paint().apply {
                color = Color.parseColor("#94A3B8")
                textSize = 11f
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#2E3B56")
                strokeWidth = 1.5f
            }

            var y = 52f
            val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
            canvas.drawText("DETOXQUEST WEEKLY REPORT", 40f, y, titlePaint)
            y += 22f
            canvas.drawText("Generated on $dateStr • Player: ${profile.username}", 40f, y, mutedPaint)
            y += 18f
            canvas.drawLine(40f, y, 555f, y, dividerPaint)

            y += 28f
            canvas.drawText("PERFORMANCE & SCREEN TIME IMPROVEMENT", 40f, y, subPaint)
            y += 22f
            val avgWeek = if (profile.weeklyScreenMinutes.isNotEmpty()) profile.weeklyScreenMinutes.average().toInt() else profile.todayScreenMinutes.toInt()
            val base = profile.baselineScreenMinutes.toInt().coerceAtLeast(1)
            val deltaPct = (((base - avgWeek).toFloat() / base) * 100f).toInt()
            canvas.drawText("Total Points: ${profile.points} pts   |   Weekly Points: ${profile.weeklyPoints} pts   |   Streak: ${profile.streakDays} days", 40f, y, bodyPaint)
            y += 20f
            canvas.drawText("Onboarding Baseline: ${base}m/day   |   Weekly Average: ${avgWeek}m/day   |   Change: ${if (deltaPct >= 0) "+$deltaPct% better" else "$deltaPct%"}", 40f, y, bodyPaint)

            if (squad != null) {
                y += 32f
                canvas.drawLine(40f, y, 555f, y, dividerPaint)
                y += 26f
                canvas.drawText("SQUAD STANDINGS: ${squad.name.uppercase()} (CYCLE #${squad.cycleNumber})", 40f, y, subPaint)
                y += 22f
                members.sortedByDescending { it.weeklyPoints }.take(10).forEachIndexed { idx, m ->
                    val crown = if (m.userId == squad.leaderUid) " [LEADER]" else ""
                    canvas.drawText("${idx + 1}. ${m.username}$crown — ${m.weeklyPoints} weekly pts (${m.todayScreenMinutes}m today)", 48f, y, bodyPaint)
                    y += 18f
                }
            }

            y += 22f
            canvas.drawLine(40f, y, 555f, y, dividerPaint)
            y += 26f
            canvas.drawText("WEEKLY VOTES & APPEAL OUTCOMES (${proposals.size})", 40f, y, subPaint)
            y += 22f
            if (proposals.isEmpty()) {
                canvas.drawText("No votes or appeals submitted in this cycle.", 48f, y, mutedPaint)
            } else {
                proposals.take(14).forEach { p ->
                    if (y > 780f) return@forEach
                    val summary = "[${p.status}] ${p.title} • Yes: ${p.approveUids.size} / No: ${p.rejectUids.size} (Req: ${p.requiredMajority})"
                    canvas.drawText(summary.take(78), 48f, y, bodyPaint)
                    y += 16f
                    canvas.drawText("   Statement: ${p.statement.take(74)}", 48f, y, mutedPaint)
                    y += 20f
                }
            }

            document.finishPage(page)

            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(reportsDir, "DetoxQuest_Weekly_Report_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { out -> document.writeTo(out) }
            document.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "DetoxQuest Weekly PDF Report")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Export Weekly Report PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
