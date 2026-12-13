package br.gadelha.casododia.di

import android.content.Context
import androidx.room.Room
import br.gadelha.casododia.data.progresso.ProgressoDao
import br.gadelha.casododia.data.progresso.ProgressoDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun progressoDatabase(@ApplicationContext context: Context): ProgressoDatabase =
        Room.databaseBuilder(context, ProgressoDatabase::class.java, "progresso.db").build()

    @Provides
    fun progressoDao(db: ProgressoDatabase): ProgressoDao = db.progressoDao()

    @Provides
    @Singleton
    fun clock(): Clock = Clock.systemDefaultZone()
}
