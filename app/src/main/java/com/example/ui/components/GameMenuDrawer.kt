package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MarkColorOption
import com.example.data.PatternGroup
import com.example.data.PatternRule
import com.example.ui.theme.BingoRed
import com.example.ui.theme.ZemenGreen
import com.example.ui.theme.ZemenGreenDark

/**
 * Game Menu Drawer ("ሜኑ ጸወታ") containing Share QR Card, Actions, Mark Color Picker,
 * collapsible Tigrinya Pattern Sorting Rules, and Numbers Offset controls.
 *
 * Intentionally omits JSON Import UI per user specification.
 */
@Composable
fun GameMenuDrawerContent(
  selectedMarkColor: MarkColorOption,
  selectedRules: Set<PatternRule>,
  numberOffset: Int,
  onClose: () -> Unit,
  onOpenQr: () -> Unit,
  onClearMarks: () -> Unit,
  onDeleteAll: () -> Unit,
  onSelectMarkColor: (MarkColorOption) -> Unit,
  onToggleRule: (PatternRule) -> Unit,
  onClearRules: () -> Unit,
  onAdjustOffset: (Int) -> Unit,
  onResetOffset: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val expandedGroups = remember {
    mutableStateMapOf<PatternGroup, Boolean>().apply {
      put(PatternGroup.LINES, true)
    }
  }
  val rulesByGroup = remember { PatternRule.entries.groupBy { it.group } }

  Surface(
    modifier = modifier
      .fillMaxHeight()
      .widthIn(min = 300.dp, max = 350.dp)
      .fillMaxWidth(0.86f)
      .testTag("game_menu_drawer"),
    color = MaterialTheme.colorScheme.surface,
    shadowElevation = 16.dp,
  ) {
    Column(modifier = Modifier.fillMaxHeight()) {
      // Green Drawer Header ("ሜኑ ጸወታ")
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(ZemenGreen)
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.game_menu_title),
            color = Color.White,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("menu_close_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_close),
              tint = Color.White,
            )
          }
        }
      }

      // Scrollable menu body
      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState())
          .windowInsetsPadding(WindowInsets.navigationBars)
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // 1. Share QR Card Button
        Button(
          onClick = {
            onClose()
            onOpenQr()
          },
          colors = ButtonDefaults.buttonColors(containerColor = ZemenGreenDark),
          shape = RoundedCornerShape(14.dp),
          contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("menu_share_qr_button"),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_qr_code),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = stringResource(R.string.menu_share_qr),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
          )
        }

        // 2. ተግባራት (Actions)
        MenuSection(title = stringResource(R.string.menu_actions)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                onClearMarks()
                onClose()
              },
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("menu_clear_marks_button"),
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_clear_marks),
                contentDescription = null,
                tint = ZemenGreen,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.action_clear_marks),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Button(
              onClick = {
                onClose()
                onDeleteAll()
              },
              colors = ButtonDefaults.buttonColors(containerColor = BingoRed),
              shape = RoundedCornerShape(12.dp),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("menu_delete_all_button"),
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_delete_sweep),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.action_delete_all),
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // 3. ሕብሪ ምልክት (Mark Color Picker - 6 swatches)
        MenuSection(title = stringResource(R.string.menu_mark_color)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            MarkColorOption.entries.forEach { option ->
              val isActive = option == selectedMarkColor
              Box(
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 24.dp),
                    role = Role.RadioButton,
                    onClick = { onSelectMarkColor(option) },
                  )
                  .semantics {
                    contentDescription = "${option.label}${if (isActive) ", selected" else ""}"
                  }
                  .testTag("mark_color_${option.id}"),
                contentAlignment = Alignment.Center,
              ) {
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(option.color)
                    .border(
                      width = if (isActive) 3.dp else 1.5.dp,
                      color = if (isActive) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.6f),
                      shape = CircleShape,
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (isActive) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }
          }
        }

        // 4. ካርድታት ሰርዕ (Collapsible Pattern Rules Accordion)
        MenuSection(
          title = stringResource(R.string.menu_sort_rules),
          trailingBadge = if (selectedRules.isNotEmpty()) "${selectedRules.size}" else null,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PatternGroup.entries.forEach { group ->
              val rules = rulesByGroup[group].orEmpty()
              val isExpanded = expandedGroups[group] == true
              val activeInGroup = rules.count { it in selectedRules }

              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(48.dp)
                      .clickable { expandedGroups[group] = !isExpanded }
                      .padding(horizontal = 12.dp)
                      .testTag("rule_group_${group.name}"),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = group.title,
                      style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    if (activeInGroup > 0) {
                      Box(
                        modifier = Modifier
                          .clip(CircleShape)
                          .background(ZemenGreen)
                          .padding(horizontal = 7.dp, vertical = 2.dp),
                      ) {
                        Text(
                          text = activeInGroup.toString(),
                          color = Color.White,
                          fontSize = 10.sp,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                      Spacer(modifier = Modifier.width(6.dp))
                    }
                    Icon(
                      painter = painterResource(if (isExpanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more),
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(22.dp),
                    )
                  }

                  AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(),
                    exit = shrinkVertically(),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    ) {
                      rules.forEachIndexed { idx, rule ->
                        val checked = rule in selectedRules
                        Row(
                          modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleRule(rule) }
                            .padding(end = 10.dp)
                            .testTag("rule_${rule.code}"),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleRule(rule) },
                            colors = CheckboxDefaults.colors(
                              checkedColor = ZemenGreen,
                              checkmarkColor = Color.White,
                            ),
                          )
                          Text(
                            text = rule.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                              fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                          )
                          Spacer(modifier = Modifier.width(6.dp))
                          Box(
                            modifier = Modifier
                              .clip(RoundedCornerShape(6.dp))
                              .background(
                                if (checked) ZemenGreen.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant
                              )
                              .padding(horizontal = 6.dp, vertical = 2.dp),
                          ) {
                            Text(
                              text = rule.code,
                              fontSize = 10.sp,
                              fontWeight = FontWeight.ExtraBold,
                              color = if (checked) ZemenGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                        }
                        if (idx < rules.lastIndex) {
                          HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(horizontal = 12.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedButton(
              onClick = onClearRules,
              enabled = selectedRules.isNotEmpty(),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("menu_clear_rules_button"),
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_filter_off),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.action_clear_rules),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
              )
            }
          }
        }

        // 5. ቁጽጽር ፊደል / Numbers Offset
        MenuSection(title = stringResource(R.string.menu_numbers_offset)) {
          val offsetDisplay = if (numberOffset >= 0) "+$numberOffset" else "$numberOffset"
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OutlinedButton(
              onClick = { onAdjustOffset(-1) },
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier
                .width(48.dp)
                .height(48.dp)
                .testTag("offset_minus_button"),
            ) {
              Text("-1", fontWeight = FontWeight.ExtraBold)
            }
            Box(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Numbers: $offsetDisplay",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            OutlinedButton(
              onClick = { onAdjustOffset(1) },
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier
                .width(48.dp)
                .height(48.dp)
                .testTag("offset_plus_button"),
            ) {
              Text("+1", fontWeight = FontWeight.ExtraBold)
            }
            OutlinedButton(
              onClick = onResetOffset,
              enabled = numberOffset != 0,
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 8.dp),
              modifier = Modifier
                .height(48.dp)
                .testTag("offset_reset_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.btn_reset),
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(3.dp))
              Text(stringResource(R.string.btn_reset), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
        Spacer(modifier = Modifier.height(2.dp))

        // 6. Developer Contact Card (ኣለም ሓዱሽ / 0985 00 5583)
        val context = LocalContext.current
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = ZemenGreen.copy(alpha = 0.1f),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ZemenGreen.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable {
              val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:0985005583"))
              try {
                context.startActivity(dialIntent)
              } catch (_: Exception) {
                // No dialer available
              }
            }
            .testTag("menu_developer_contact"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(ZemenGreen),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_phone),
                contentDescription = stringResource(R.string.cd_call_developer),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.developer_name),
                style = MaterialTheme.typography.titleSmall.copy(
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 15.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.developer_phone),
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp,
                ),
                color = ZemenGreen,
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun MenuSection(
  title: String,
  trailingBadge: String? = null,
  content: @Composable () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = ZemenGreen,
        modifier = Modifier.weight(1f),
      )
      if (trailingBadge != null) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ZemenGreen.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
          Text(
            text = "$trailingBadge active",
            color = ZemenGreen,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
    content()
    HorizontalDivider(
      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
      thickness = 1.dp,
    )
  }
}
