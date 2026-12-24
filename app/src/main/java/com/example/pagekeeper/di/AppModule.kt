package com.example.pagekeeper.di

import android.content.Context
import androidx.room.Room
import com.example.pagekeeper.data.fb2.XmlPullFb2MetadataParser
import com.example.pagekeeper.data.local.BookDao
import com.example.pagekeeper.data.local.PageKeeperDatabase
import com.example.pagekeeper.data.repository.BookRepositoryImpl
import com.example.pagekeeper.data.storage.AndroidBookFileStorage
import com.example.pagekeeper.domain.fb2.Fb2MetadataParser
import com.example.pagekeeper.domain.repository.BookRepository
import com.example.pagekeeper.domain.storage.BookFileStorage
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindBookRepository(impl: BookRepositoryImpl): BookRepository

    @Binds
    @Singleton
    abstract fun bindBookFileStorage(impl: AndroidBookFileStorage): BookFileStorage

    @Binds
    @Singleton
    abstract fun bindFb2MetadataParser(impl: XmlPullFb2MetadataParser): Fb2MetadataParser

    companion object {
        private const val DATABASE_NAME = "pagekeeper.db"

        @Provides
        @Singleton
        fun providePageKeeperDatabase(
            @ApplicationContext context: Context,
        ): PageKeeperDatabase = Room.databaseBuilder(
            context,
            PageKeeperDatabase::class.java,
            DATABASE_NAME,
        ).build()

        @Provides
        fun provideBookDao(database: PageKeeperDatabase): BookDao = database.bookDao()

        @Provides
        @IoDispatcher
        fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

        @Provides
        @DefaultDispatcher
        fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default
    }
}
