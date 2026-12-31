package com.dhafer.repraid

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** The start of the app. It holds everything Hilt makes once for the whole app. */
@HiltAndroidApp
class RepRaidApplication : Application()
