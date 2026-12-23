package com.example.pagekeeper.core.fb2

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class Fb2BindingsModule {

    @Binds
    @Singleton
    abstract fun bindFb2MetadataParser(impl: XmlPullFb2MetadataParser): Fb2MetadataParser
}
