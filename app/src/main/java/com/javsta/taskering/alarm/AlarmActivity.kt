Button(
                            onClick = {
                                if (taskId != -1L && alarmId != -1) {
                                    TaskRepository.completeReminderSlot(applicationContext, taskId, alarmId)
                                }
                                dismissNotificationAndClose(alarmId)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(completeLabel, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
