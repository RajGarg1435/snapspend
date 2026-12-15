package com.rajgarg.snapspend.di

import android.content.Context
import androidx.room.Room
import com.rajgarg.snapspend.data.db.CategoryDao
import com.rajgarg.snapspend.data.db.ExpenseDao
import com.rajgarg.snapspend.data.db.SnapSpendDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SnapSpendDatabase =
        Room.databaseBuilder(context, SnapSpendDatabase::class.java, "snapspend.db").build()

    @Provides
    fun provideExpenseDao(database: SnapSpendDatabase): ExpenseDao = database.expenseDao()

    @Provides
    fun provideCategoryDao(database: SnapSpendDatabase): CategoryDao = database.categoryDao()
}