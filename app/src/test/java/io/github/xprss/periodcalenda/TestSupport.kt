package io.github.xprss.periodcalenda

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import io.github.xprss.periodcalenda.data.PeriodRepository

/** Fresh storage, fresh repository and a synchronous test WorkManager. */
fun freshRepository(): PeriodRepository {
    val context: Context = ApplicationProvider.getApplicationContext()
    WorkManagerTestInitHelper.initializeTestWorkManager(
        context,
        Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
    )
    context.getSharedPreferences("cycle", Context.MODE_PRIVATE).edit().clear().commit()
    PeriodRepository.resetForTests()
    return PeriodRepository.get(context)
}
