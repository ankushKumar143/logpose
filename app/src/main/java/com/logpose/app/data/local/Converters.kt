package com.logpose.app.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter fun fromType(type: TransactionType): String = type.name
    @TypeConverter fun toType(value: String): TransactionType = TransactionType.valueOf(value)
}
