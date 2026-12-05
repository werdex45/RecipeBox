package ru.werdex.recipebox

import android.app.Application
import ru.werdex.recipebox.di.AppContainer

class RecipeBoxApp : Application() {

    val container: AppContainer by lazy { AppContainer(this) }
}