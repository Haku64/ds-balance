package io.github.haku64.dsbalance.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.haku64.dsbalance.AppContainer
import io.github.haku64.dsbalance.DSBalanceApp

/** 从 Application 级容器手动注入依赖创建 ViewModel，作用域跟随当前导航页面。 */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (AppContainer) -> VM): VM {
    val context = LocalContext.current
    val container = remember(context) { (context.applicationContext as DSBalanceApp).container }
    return viewModel(
        factory = viewModelFactory {
            initializer { create(container) }
        },
    )
}
