package com.buraqstudios.lifeos.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.buraqstudios.lifeos.MainActivity
import com.buraqstudios.lifeos.R
import com.buraqstudios.lifeos.data.LifeOsRepository
import com.buraqstudios.lifeos.model.TransactionType
import java.time.LocalDate

class LifeOsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, LifeOsWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        private fun updateWidget(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val state = LifeOsRepository(context).loadState()
            val openTasks = state.tasks.filter { !it.isDone }
            val topText = if (openTasks.isEmpty()) {
                "All tasks completed! Great job."
            } else {
                openTasks.take(2).joinToString(" · ") { it.title }
            }

            val monthPrefix = LocalDate.now().toString().take(7)
            val monthSpent = state.transactions
                .filter { it.type == TransactionType.EXPENSE && it.date.startsWith(monthPrefix) }
                .sumOf { it.amount }
            val walletTotal = state.wallets.sumOf { it.balance }

            val views = RemoteViews(context.packageName, R.layout.widget_lifeos).apply {
                setTextViewText(R.id.widget_xp, "${state.profile.xp} XP")
                setTextViewText(R.id.widget_tasks_summary, "${openTasks.size} open: $topText")
                setTextViewText(R.id.widget_spend, "Month: ₹${"%.0f".format(monthSpent)}")
                setTextViewText(R.id.widget_wallet, "Wallet: ₹${"%.0f".format(walletTotal)}")

                val launchIntent = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, launchIntent)
            }

            mgr.updateAppWidget(widgetId, views)
        }
    }
}
