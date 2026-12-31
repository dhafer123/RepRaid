package com.dhafer.repraid.di

import android.content.Context
import com.dhafer.repraid.BuildConfig
import com.dhafer.repraid.camera.CameraXFrontCamera
import com.dhafer.repraid.camera.FrontCamera
import com.dhafer.repraid.fight.FightEffects
import com.dhafer.repraid.fight.PhoneFightEffects
import com.dhafer.repraid.history.FightDatabase
import com.dhafer.repraid.history.FinishedFightDao
import com.dhafer.repraid.history.fightDatabase
import com.dhafer.repraid.pose.BodyTracker
import com.dhafer.repraid.pose.MediaPipeBodyTracker
import com.dhafer.repraid.record.WorkoutRecorder
import com.dhafer.repraid.sound.EffectSettings
import com.dhafer.repraid.sound.GameSounds
import com.dhafer.repraid.sound.MusicPlayer
import com.dhafer.repraid.sound.PhoneGameSounds
import com.dhafer.repraid.sound.PhoneMusicPlayer
import com.dhafer.repraid.sound.decode
import com.dhafer.repraid.sound.gameSoundPool
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.ActivityRetainedLifecycle
import dagger.hilt.android.ViewModelLifecycle
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ActivityRetainedScoped
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

// The one place that decides what is behind each interface, and how long it lives.
// Classes that need no decision, like HeroStore, say "@Inject constructor" themselves and aren't in here.

/** The thread for the pose model. Without a name, Hilt couldn't tell two dispatchers apart. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class TrackingDispatcher

/** For work that has to be finished even when the screen that started it is gone. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppScope

/** What the app keeps for good. There is one of each, because two open databases wouldn't see each other's changes. */
@Module
@InstallIn(SingletonComponent::class)
object HistoryModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): FightDatabase = fightDatabase(context)

    @Provides
    fun finishedFights(database: FightDatabase): FinishedFightDao = database.finishedFights()

    @Provides
    @Singleton
    @AppScope
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}

/** What sees the player. Each fight has its own. */
@Module
@InstallIn(ViewModelComponent::class)
object CameraModule {
    @Provides
    fun frontCamera(@ApplicationContext context: Context): FrontCamera = CameraXFrontCamera(context)

    @Provides
    fun bodyTracker(@ApplicationContext context: Context): BodyTracker = MediaPipeBodyTracker(context)

    @Provides
    @TrackingDispatcher
    fun trackingDispatcher(): CoroutineDispatcher = Dispatchers.Default

    /** Only in debug builds. Players are promised that only their fight results are saved. */
    @Provides
    fun workoutRecorder(@ApplicationContext context: Context): WorkoutRecorder? =
        if (BuildConfig.DEBUG) WorkoutRecorder(workoutFolder(context)) else null

    /** Android copies an app's files to the user's Google account, except the ones in this folder. */
    private fun workoutFolder(context: Context) = File(context.noBackupFilesDir, "workouts")
}

/** What is heard and felt, for as long as the view model that asks for it. */
@Module
@InstallIn(ViewModelComponent::class)
object SoundModule {
    @Provides
    fun fightEffects(
        @ApplicationContext context: Context,
        settings: EffectSettings,
        lifecycle: ViewModelLifecycle,
    ): FightEffects {
        val effects = PhoneFightEffects(context, settings, gameSoundPool())
        lifecycle.addOnClearedListener { effects.close() }
        return effects
    }

    /** The view model [com.dhafer.repraid.sound.Music] closes it. */
    @Provides
    fun musicPlayer(@ApplicationContext context: Context): MusicPlayer = PhoneMusicPlayer { context.decode(it) }
}

/** The sounds of the buttons and screens, from opening the app until it is closed. Turning the phone keeps them. */
@Module
@InstallIn(ActivityRetainedComponent::class)
object GameSoundModule {
    @Provides
    @ActivityRetainedScoped
    fun gameSounds(
        @ApplicationContext context: Context,
        settings: EffectSettings,
        lifecycle: ActivityRetainedLifecycle,
    ): GameSounds {
        val sounds = PhoneGameSounds(context, settings, gameSoundPool())
        lifecycle.addOnClearedListener { sounds.close() }
        return sounds
    }
}
