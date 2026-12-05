package com.example

import android.app.Application
import com.example.core.data.AppGraph
import com.example.core.data.AppGraphProvider

class FrenchGrammarApplication : Application(), AppGraphProvider {
  override val appGraph: AppGraph by lazy { AppGraph(this) }
}
