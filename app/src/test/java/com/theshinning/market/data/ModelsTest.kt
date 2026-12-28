package com.theshinning.market.data

import org.junit.Assert.*
import org.junit.Test

class ModelsTest {
    @Test fun rolesAreDistinct() { assertEquals(3, Role.entries.size); assertTrue(Role.ADMIN != Role.SELLER) }
    @Test fun paymentsExplicitlyDemo() { assertTrue(PayMethod.CARD_DEMO.label.contains("تجريبية")) }
    @Test fun newOrdersStartNew() {
        val order = Order("o", "u", "s", listOf(OrderItem("p", "sample", 5.0, 2)), 10.0, PayMethod.COD, "Amman, Jordan")
        assertEquals(DeliveryState.NEW, order.status)
    }
}
