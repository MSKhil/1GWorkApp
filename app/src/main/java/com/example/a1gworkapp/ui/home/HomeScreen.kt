package com.example.a1gworkapp.ui.home

import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.a1gworkapp.ui.components.Header
import com.example.a1gworkapp.ui.components.SalaryCard
import com.example.a1gworkapp.ui.components.TaskCard


@OptIn(ExperimentalMaterialApi::class)
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onLogoutClick: () -> Unit,
    onToggleBalance: () -> Unit,
    onOpenSalaryTable: () -> Unit,
    onOpenScheduleTable: () -> Unit
) {
    val context = LocalContext.current
    val motivationUrl = "https://docs.google.com/spreadsheets/d/1ynj_7wBLXgnFCaqLhr_OTuv61fm_reU0/edit?gid=1355084412#gid=1355084412"
    val actionsUrl = "https://docs.google.com/spreadsheets/d/1swtOJv0Lu5_Mu1USUltOeAg2FQFw4eiZTxLO3bTDo1s/edit?gid=0#gid=0"

    val pullRefreshState = rememberPullRefreshState(
        refreshing = state.isRefreshing,
        onRefresh = onRefresh
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pullRefresh(pullRefreshState)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.currentSalary != null) {
                    val salary = state.currentSalary

                    Header(
                        workName = salary.employee,
                        month = salary.month,
                        dayCount = salary.workShift,
                        alarmConfig = state.alarmConfig,
                        onLogoutClick = onLogoutClick
                    )

                    SalaryCard(
                        salary = salary.salary.toInt(),
                        cash = salary.cash.toInt(),
                        card = salary.card.toInt(),
                        isHidden = state.isBalanceHidden,
                        onToggleHidden = onToggleBalance,
                        onDoubleTap = onOpenSalaryTable
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    TaskCard(
                        thisWeekSchedule = state.thisWeekSchedule,
                        nextWeekSchedule = state.nextWeekSchedule,
                    )
                } else {
                    Spacer(modifier = Modifier.height(200.dp))
                    if (state.isRefreshing) {
                        Text("Загрузка данных...", modifier = Modifier.padding(16.dp))
                    }
                }
                Spacer(modifier = Modifier.height(80.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FloatingBottomButton(
                    text = "Акция",
                    onclick = {
                        val intent = Intent(Intent.ACTION_VIEW, actionsUrl.toUri())
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f)
                )
                FloatingBottomButton(
                    text = "Мотивация",
                    onclick = {
                        val intent = Intent(Intent.ACTION_VIEW, motivationUrl.toUri())
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            PullRefreshIndicator(
                refreshing = state.isRefreshing,
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter),
                backgroundColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            )
            if (state.errorMessage != null) {
            }
        }
    }
}
@Composable
fun FloatingBottomButton(
    text: String,
    onclick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onclick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Text(text = text)
    }
}
