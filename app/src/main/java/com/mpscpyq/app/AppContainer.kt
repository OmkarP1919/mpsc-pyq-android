package com.mpscpyq.app

import android.content.Context
import com.mpscpyq.app.data.local.MpscDatabase
import com.mpscpyq.app.data.prefs.UserPreferencesRepository
import com.mpscpyq.app.data.repository.QuestionBankRepository
import com.mpscpyq.app.data.repository.TestRepository

class AppContainer(context: Context) {
    val database: MpscDatabase = MpscDatabase.getInstance(context)
    val preferences: UserPreferencesRepository = UserPreferencesRepository(context)
    val questionBankRepository: QuestionBankRepository =
        QuestionBankRepository(context, database, preferences)
    val testRepository: TestRepository = TestRepository(database)
}
