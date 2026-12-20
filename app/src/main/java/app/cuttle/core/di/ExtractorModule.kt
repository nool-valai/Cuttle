package app.cuttle.core.di

import app.cuttle.data.extractor.ExtractorRepository
import app.cuttle.data.extractor.ExtractorRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ExtractorModule {

    @Binds
    @Singleton
    abstract fun bindExtractorRepository(
        impl: ExtractorRepositoryImpl,
    ): ExtractorRepository
}
