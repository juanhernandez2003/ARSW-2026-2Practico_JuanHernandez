/*
 * Copyright (C) 2016 Pivotal Software, Inc.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package edu.eci.arsw.myrestaurant.restcontrollers;

import edu.eci.arsw.myrestaurant.model.Order;
import edu.eci.arsw.myrestaurant.model.RestaurantProduct;
import edu.eci.arsw.myrestaurant.services.OrderServicesException;
import edu.eci.arsw.myrestaurant.services.RestaurantOrderServices;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST que expone el recurso "/orders".
 *
 * @author hcadavid
 */
@RestController
@RequestMapping(value = "/orders")
public class OrdersAPIController {

    @Autowired
    private RestaurantOrderServices orderServices;

    /**
     * GET /orders : retorna en JSON todas las órdenes, cada una con el listado
     * de sus productos y el valor total de la cuenta (calculado con
     * BasicBillCalculator).
     */
    @RequestMapping(method = RequestMethod.GET)
    public ResponseEntity<?> getOrders() {
        try {
            List<Map<String, Object>> response = new ArrayList<>();
            for (Integer table : new TreeSet<>(orderServices.getTablesWithOrders())) {
                Order order = orderServices.getTableOrder(table);
                if (order == null) {
                    continue; // la mesa se liberó mientras se armaba la respuesta
                }
                List<Map<String, Object>> products = new ArrayList<>();
                for (String productName : order.getOrderedDishes()) {
                    RestaurantProduct product = orderServices.getProductByName(productName);
                    int amount = order.getDishOrderedAmount(productName);
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("product", productName);
                    item.put("amount", amount);
                    item.put("unitPrice", product.getPrice());
                    item.put("subtotal", amount * product.getPrice());
                    products.add(item);
                }
                Map<String, Object> orderBill = new LinkedHashMap<>();
                orderBill.put("tableNumber", table);
                orderBill.put("products", products);
                orderBill.put("total", orderServices.calculateTableBill(table));
                response.add(orderBill);
            }
            return new ResponseEntity<>(response, HttpStatus.OK);
        } catch (OrderServicesException ex) {
            Logger.getLogger(OrdersAPIController.class.getName()).log(Level.SEVERE, null, ex);
            return new ResponseEntity<>(ex.getMessage(), HttpStatus.NOT_FOUND);
        }
    }

}
