package com.example.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.routes.AppRoute

private enum class DrawerAccordionSection {
    TRANSFERS,
    ITEMS,
    REPORTS,
    SETTINGS,
}

@Composable
fun AppAccordionDrawerContent(
    activeRoomName: String?,
    itemCount: Int,
    backupCount: Int,
    onNavigateRoute: (AppRoute) -> Unit,
    onRequestClearList: () -> Unit,
    onExitToOnboarding: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Regra preservada do HTML: apenas 1 grupo do accordion aberto por vez
    var expandedSection by rememberSaveable { mutableStateOf<DrawerAccordionSection?>(DrawerAccordionSection.TRANSFERS) }

    fun toggle(section: DrawerAccordionSection) {
        expandedSection = if (expandedSection == section) null else section
    }

    ModalDrawerSheet(
        modifier = modifier.testTag("accordion_drawer_sheet"),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Cabeçalho do Menu Lateral
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_app_logo_raw_1796795667346),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = activeRoomName ?: "Sem sala ativa",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 1. Transferências
            DrawerAccordionGroup(
                title = "Transferências",
                icon = Icons.Filled.LocalShipping,
                expanded = expandedSection == DrawerAccordionSection.TRANSFERS,
                onToggle = { toggle(DrawerAccordionSection.TRANSFERS) },
                testTag = "drawer_group_transfers",
            ) {
                DrawerSubItem(
                    label = "Início / Nova Transferência",
                    icon = Icons.Filled.AddBox,
                    onClick = {
                        onCloseDrawer()
                        onNavigateRoute(AppRoute.Conference)
                    },
                    testTag = "drawer_item_new_transfer",
                )
                DrawerSubItem(
                    label = "Ir para Conferência ($itemCount)",
                    icon = Icons.Filled.Inventory2,
                    onClick = {
                        onCloseDrawer()
                        onNavigateRoute(AppRoute.Conference)
                    },
                    testTag = "drawer_item_go_conference",
                )
                DrawerSubItem(
                    label = "Histórico de Transferências",
                    icon = Icons.Filled.History,
                    onClick = {
                        onCloseDrawer()
                        onNavigateRoute(AppRoute.History)
                    },
                    testTag = "drawer_item_history",
                )
                DrawerSubItem(
                    label = "Limpar Lista Atual",
                    icon = Icons.Filled.DeleteSweep,
                    enabled = itemCount > 0,
                    onClick = {
                        onCloseDrawer()
                        onRequestClearList()
                    },
                    testTag = "drawer_item_clear_list",
                )
            }

            // 2. Itens (Inclui Importar Lista em destaque!)
            DrawerAccordionGroup(
                title = "Itens e Importação",
                icon = Icons.Filled.ShoppingCart,
                expanded = expandedSection == DrawerAccordionSection.ITEMS,
                onToggle = { toggle(DrawerAccordionSection.ITEMS) },
                testTag = "drawer_group_items",
            ) {
                DrawerSubItem(
                    label = "Importar Lista (PDF / CSV / Texto)",
                    icon = Icons.Filled.FileUpload,
                    onClick = {
                        onCloseDrawer()
                        onNavigateRoute(AppRoute.ImportItems)
                    },
                    testTag = "drawer_item_import_list",
                )
                DrawerSubItem(
                    label = "Pesquisar / Conferir Item",
                    icon = Icons.Filled.Search,
                    onClick = {
                        onCloseDrawer()
                        onNavigateRoute(AppRoute.Conference)
                    },
                    testTag = "drawer_item_search_item",
                )
            }

            // 3. Relatórios
            DrawerAccordionGroup(
                title = "Relatórios e Auditoria",
                icon = Icons.Filled.Analytics,
                expanded = expandedSection == DrawerAccordionSection.REPORTS,
                onToggle = { toggle(DrawerAccordionSection.REPORTS) },
                testTag = "drawer_group_reports",
            ) {
                DrawerSubItem(
                    label = "Resumo e Exportações",
                    icon = Icons.Filled.Analytics,
                    onClick = {
                        onCloseDrawer()
                        onNavigateRoute(AppRoute.Reports)
                    },
                    testTag = "drawer_item_reports",
                )
                DrawerSubItem(
                    label = "Auditoria, Alertas e Desfazer ($backupCount)",
                    icon = Icons.Filled.FactCheck,
                    onClick = {
                        onCloseDrawer()
                        onNavigateRoute(AppRoute.AuditLogs)
                    },
                    testTag = "drawer_item_audit",
                )
            }

            // 4. Configurações & Sobre
            DrawerAccordionGroup(
                title = "Configurações",
                icon = Icons.Filled.Settings,
                expanded = expandedSection == DrawerAccordionSection.SETTINGS,
                onToggle = { toggle(DrawerAccordionSection.SETTINGS) },
                testTag = "drawer_group_settings",
            ) {
                DrawerSubItem(
                    label = "Aparência, Paletas e Fonte",
                    icon = Icons.Filled.Palette,
                    onClick = {
                        onCloseDrawer()
                        onNavigateRoute(AppRoute.Settings)
                    },
                    testTag = "drawer_item_appearance",
                )
                DrawerSubItem(
                    label = "Sons, Bipes e Leitores Físicos",
                    icon = Icons.Filled.GraphicEq,
                    onClick = {
                        onCloseDrawer()
                        onNavigateRoute(AppRoute.SoundSettings)
                    },
                    testTag = "drawer_item_sound_settings",
                )
                DrawerSubItem(
                    label = "Sobre o Aplicativo",
                    icon = Icons.Filled.Info,
                    onClick = {
                        onCloseDrawer()
                        onNavigateRoute(AppRoute.About)
                    },
                    testTag = "drawer_item_about",
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            NavigationDrawerItem(
                label = { Text("Sobre o Aplicativo") },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onNavigateRoute(AppRoute.About)
                },
                icon = {
                    Icon(Icons.Filled.Info, contentDescription = "Sobre o aplicativo")
                },
                modifier = Modifier.testTag("drawer_quick_about"),
            )

            NavigationDrawerItem(
                label = { Text("Sair para Boas-vindas") },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onExitToOnboarding()
                },
                icon = {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sair")
                },
                modifier = Modifier.testTag("drawer_item_exit"),
            )
        }
    }
}

@Composable
private fun DrawerAccordionGroup(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (expanded) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Recolher $title" else "Expandir $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun DrawerSubItem(
    label: String,
    icon: ImageVector,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String,
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
            )
        },
        selected = false,
        onClick = { if (enabled) onClick() },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
            )
        },
        modifier = Modifier.testTag(testTag),
    )
}
