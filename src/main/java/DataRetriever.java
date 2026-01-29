import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class DataRetriever {
    Dish findDishById(Integer id) {
        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();
        try {
            PreparedStatement preparedStatement = connection.prepareStatement(
                    """
                            select dish.id as dish_id, dish.name as dish_name, dish_type, dish.selling_price as dish_price
                            from dish
                            where dish.id = ?;
                            """);
            preparedStatement.setInt(1, id);
            ResultSet resultSet = preparedStatement.executeQuery();
            if (resultSet.next()) {
                Dish dish = new Dish();
                dish.setId(resultSet.getInt("dish_id"));
                dish.setName(resultSet.getString("dish_name"));
                dish.setDishType(DishTypeEnum.valueOf(resultSet.getString("dish_type")));
                dish.setPrice(resultSet.getObject("dish_price") == null
                        ? null : resultSet.getDouble("dish_price"));
                dish.setDishIngredients(findIngredientByDishId(id));
                return dish;
            }
            dbConnection.closeConnection(connection);
            throw new RuntimeException("Dish not found " + id);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }


    Ingredient saveIngredient(Ingredient toSave) {
        String upsertIngredientSql = """
                    INSERT INTO ingredient (id, name, price, category)
                    VALUES (?, ?, ?, ?::dish_type)
                    ON CONFLICT (id) DO UPDATE
                    SET name = EXCLUDED.name,
                        category = EXCLUDED.category,
                        price = EXCLUDED.price
                    RETURNING id
                """;

        try (Connection conn = new DBConnection().getConnection()) {
            conn.setAutoCommit(false);
            Integer ingredientId;
            try (PreparedStatement ps = conn.prepareStatement(upsertIngredientSql)) {
                if (toSave.getId() != null) {
                    ps.setInt(1, toSave.getId());
                } else {
                    ps.setInt(1, getNextSerialValue(conn, "ingredient", "id"));
                }
                if (toSave.getPrice() != null) {
                    ps.setDouble(2, toSave.getPrice());
                } else {
                    ps.setNull(2, Types.DOUBLE);
                }
                ps.setString(3, toSave.getName());
                ps.setString(4, toSave.getCategory().name());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    ingredientId = rs.getInt(1);
                }
            }

            insertIngredientStockMovements(conn, toSave);

            conn.commit();
            return findIngredientById(ingredientId);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Order findOrderByReference(String reference) {
        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();

        try {
            PreparedStatement preparedStatement = connection.prepareStatement(
                    """
                    SELECT o.id, o.reference, o.creation_datetime, o.payment_status, s.id as sale_id, s.creation_datetime as sale_creation_datetime
                    FROM "order" o
                    LEFT JOIN sale s ON o.id = s.id_order
                    WHERE o.reference = ?;
                    """);

            preparedStatement.setString(1, reference);
            ResultSet resultSet = preparedStatement.executeQuery();

            if (resultSet.next()) {
                Order order = new Order();
                order.setId(resultSet.getInt("id"));
                order.setReference(resultSet.getString("reference"));
                order.setCreationDatetime(resultSet.getTimestamp("creation_datetime").toInstant());

                String status = resultSet.getString("payment_status");
                order.setPaymentStatus(PaymentStatusEnum.valueOf(status));

                order.setDishOrders(findDishOrdersByOrderId(order.getId()));

                Integer saleId = resultSet.getObject("sale_id") != null ?
                        resultSet.getInt("sale_id") : null;

                if (saleId != null) {
                    Sale sale = new Sale();
                    sale.setId(saleId);
                    sale.setCreationDatetime(resultSet.getTimestamp("sale_creation_datetime").toInstant());
                    sale.setOrder(order);
                    order.setSale(sale);
                }

                dbConnection.closeConnection(connection);
                return order;
            }

            dbConnection.closeConnection(connection);
            throw new RuntimeException("Order not found with reference: " + reference);

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Sale createSaleFrom(Order order) {
        if (order.getPaymentStatus() != PaymentStatusEnum.PAID) {
            throw new IllegalStateException("Impossible de créer une vente pour une commande non payée.");
        }

        if (order.getSale() != null) {
            return order.getSale();
        }

        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();

        try {
            connection.setAutoCommit(false);

            String checkSaleSql = "SELECT id FROM sale WHERE id_order = ?";
            try (PreparedStatement ps = connection.prepareStatement(checkSaleSql)) {
                ps.setInt(1, order.getId());
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    Integer existingSaleId = rs.getInt("id");
                    Sale existingSale = new Sale();
                    existingSale.setId(existingSaleId);
                    existingSale.setOrder(order);
                    return existingSale;
                }
            }

            String insertSaleSql = """
                INSERT INTO sale (creation_datetime, id_order)
                VALUES (?, ?)
                RETURNING id
                """;

            Integer saleId;
            try (PreparedStatement ps = connection.prepareStatement(insertSaleSql)) {
                ps.setTimestamp(1, Timestamp.from(Instant.now()));
                ps.setInt(2, order.getId());

                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    saleId = rs.getInt(1);
                }
            }

            Sale sale = new Sale();
            sale.setId(saleId);
            sale.setCreationDatetime(Instant.now());
            sale.setOrder(order);

            connection.commit();
            dbConnection.closeConnection(connection);

            return sale;

        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ex) {
                throw new RuntimeException(ex);
            }
            throw new RuntimeException(e);
        }
    }

    private List<DishOrder> findDishOrdersByOrderId(Integer orderId) {
        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();private void insertIngredientStockMovements(Connection conn, Ingredient ingredient) {
        List<DishOrder> dishOrders = new ArrayList<>();    List<StockMovement> stockMovementList = ingredient.getStockMovementList();
            String sql = """
        try {            insert into stock_movement(id, id_ingredient, quantity, type, unit, creation_datetime)
            PreparedStatement preparedStatement = connection.prepareStatement(            values (?, ?, ?, ?::movement_type, ?::unit, ?)
                    """            on conflict (id) do nothing
                    SELECT do.id, do.id_dish, do.quantity            """;
                    FROM dish_order do    try {
                    WHERE do.id_order = ?;        PreparedStatement preparedStatement = conn.prepareStatement(sql);
                    """);        for (StockMovement stockMovement : stockMovementList) {
                        if (ingredient.getId() != null) {
            preparedStatement.setInt(1, orderId);                preparedStatement.setInt(1, ingredient.getId());
            ResultSet resultSet = preparedStatement.executeQuery();            } else {
                            preparedStatement.setInt(1, getNextSerialValue(conn, "stock_movement", "id"));
            while (resultSet.next()) {            }
                DishOrder dishOrder = new DishOrder();            preparedStatement.setInt(2, ingredient.getId());
                dishOrder.setId(resultSet.getInt("id"));            preparedStatement.setDouble(3, stockMovement.getValue().getQuantity());
                dishOrder.setQuantity(resultSet.getInt("quantity"));            preparedStatement.setObject(4, stockMovement.getType());
                            preparedStatement.setObject(5, stockMovement.getValue().getUnit());
                Integer dishId = resultSet.getInt("id_dish");            preparedStatement.setTimestamp(6, Timestamp.from(stockMovement.getCreationDatetime()));
                if (dishId != 0) {            preparedStatement.addBatch();
                    Dish dish = findDishById(dishId);        }
                    dishOrder.setDish(dish);        preparedStatement.executeBatch();
                }    } catch (SQLException e) {
                        throw new RuntimeException(e);
                dishOrders.add(dishOrder);    }
            }}

            dbConnection.closeConnection(connection);
            return dishOrders;Ingredient findIngredientById(Integer id) {
                DBConnection dbConnection = new DBConnection();
        } catch (SQLException e) {    try (Connection connection = dbConnection.getConnection()) {
            throw new RuntimeException(e);        PreparedStatement preparedStatement = connection.prepareStatement("select id, name, price, category from ingredient where id = ?;");
        }        preparedStatement.setInt(1, id);
    }        ResultSet resultSet = preparedStatement.executeQuery();
            if (resultSet.next()) {
                int idIngredient = resultSet.getInt("id");
                String name = resultSet.getString("name");
                CategoryEnum category = CategoryEnum.valueOf(resultSet.getString("category"));
                Double price = resultSet.getDouble("price");
                return new Ingredient(idIngredient, name, category, price, findStockMovementsByIngredientId(idIngredient));
            }
            throw new RuntimeException("Ingredient not found " + id);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    List<StockMovement> findStockMovementsByIngredientId(Integer id) {

        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();
        List<StockMovement> stockMovementList = new ArrayList<>();
        try {
            PreparedStatement preparedStatement = connection.prepareStatement(
                    """
                            select id, quantity, unit, type, creation_datetime
                            from stock_movement
                            where stock_movement.id_ingredient = ?;
                            """);
            preparedStatement.setInt(1, id);
            ResultSet resultSet = preparedStatement.executeQuery();
            while (resultSet.next()) {
                StockMovement stockMovement = new StockMovement();
                stockMovement.setId(resultSet.getInt("id"));
                stockMovement.setType(MovementTypeEnum.valueOf(resultSet.getString("type")));
                stockMovement.setCreationDatetime(resultSet.getTimestamp("creation_datetime").toInstant());

                StockValue stockValue = new StockValue();
                stockValue.setQuantity(resultSet.getDouble("quantity"));
                stockValue.setUnit(Unit.valueOf(resultSet.getString("unit")));
                stockMovement.setValue(stockValue);

                stockMovementList.add(stockMovement);
            }
            dbConnection.closeConnection(connection);
            return stockMovementList;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private void saveDishOrders(Connection conn, List<DishOrder> dishOrders, Integer orderId) throws SQLException {
        if (dishOrders == null || dishOrders.isEmpty()) {
            return;Dish saveDish(Dish toSave) {
        }    String upsertDishSql = """
                        INSERT INTO dish (id, selling_price, name, dish_type)
        String deleteSql = "DELETE FROM dish_order WHERE id_order = ?";                VALUES (?, ?, ?, ?::dish_type)
        try (PreparedStatement ps = conn.prepareStatement(deleteSql)) {                ON CONFLICT (id) DO UPDATE
            ps.setInt(1, orderId);                SET name = EXCLUDED.name,
            ps.executeUpdate();                    dish_type = EXCLUDED.dish_type,
        }                    selling_price = EXCLUDED.selling_price
                        RETURNING id
        String insertSql = """            """;
                INSERT INTO dish_order (id, id_order, id_dish, quantity)
                VALUES (?, ?, ?, ?)    try (Connection conn = new DBConnection().getConnection()) {
                """;        conn.setAutoCommit(false);
                Integer dishId;
        try (PreparedStatement ps = conn.prepareStatement(insertSql)) {        try (PreparedStatement ps = conn.prepareStatement(upsertDishSql)) {
            for (DishOrder dishOrder : dishOrders) {            if (toSave.getId() != null) {
                ps.setInt(1, getNextSerialValue(conn, "dish_order", "id"));                ps.setInt(1, toSave.getId());
                ps.setInt(2, orderId);            } else {
                ps.setInt(3, dishOrder.getDish().getId());                ps.setInt(1, getNextSerialValue(conn, "dish", "id"));
                ps.setInt(4, dishOrder.getQuantity());            }
                ps.addBatch();            if (toSave.getPrice() != null) {
            }                ps.setDouble(2, toSave.getPrice());
            ps.executeBatch();            } else {
        }                ps.setNull(2, Types.DOUBLE);
    }            }
                ps.setString(3, toSave.getName());
                ps.setString(4, toSave.getDishType().name());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    dishId = rs.getInt(1);
                }
            }

            List<DishIngredient> newDishIngredients = toSave.getDishIngredients();
            detachIngredients(conn, newDishIngredients);
            attachIngredients(conn, newDishIngredients);

            conn.commit();
            return findDishById(dishId);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public List<Ingredient> createIngredients(List<Ingredient> newIngredients) {
        if (newIngredients == null || newIngredients.isEmpty()) {
            return List.of();
        }
        List<Ingredient> savedIngredients = new ArrayList<>();
        DBConnection dbConnection = new DBConnection();
        Connection conn = dbConnection.getConnection();
        try {
            conn.setAutoCommit(false);
            String insertSql = """
                        INSERT INTO ingredient (id, name, category, price)
                        VALUES (?, ?, ?::ingredient_category, ?)
                        RETURNING id
                    """;
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                for (Ingredient ingredient : newIngredients) {
                    if (ingredient.getId() != null) {
                        ps.setInt(1, ingredient.getId());
                    } else {
                        ps.setInt(1, getNextSerialValue(conn, "ingredient", "id"));
                    }
                    ps.setString(2, ingredient.getName());
                    ps.setString(3, ingredient.getCategory().name());
                    ps.setDouble(4, ingredient.getPrice());

                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        int generatedId = rs.getInt(1);
                        ingredient.setId(generatedId);
                        savedIngredients.add(ingredient);
                    }
                }
                conn.commit();
                return savedIngredients;
            } catch (SQLException e) {
                conn.rollback();
                throw new RuntimeException(e);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            dbConnection.closeConnection(conn);
        }
    }


    private void detachIngredients(Connection conn, List<DishIngredient> dishIngredients) {
        Map<Integer, List<DishIngredient>> dishIngredientsGroupByDishId = dishIngredients.stream()
                .collect(Collectors.groupingBy(dishIngredient -> dishIngredient.getDish().getId()));
        dishIngredientsGroupByDishId.forEach((dishId, dishIngredientList) -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM dish_ingredient where id_dish = ?")) {
                ps.setInt(1, dishId);
                ps.executeUpdate(); // TODO: must be a grouped by batch
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    private void attachIngredients(Connection conn, List<DishIngredient> ingredients)
            throws SQLException {

        if (ingredients == null || ingredients.isEmpty()) {
            return;
        }
        String attachSql = """
                    insert into dish_ingredient (id, id_ingredient, id_dish, required_quantity, unit)
                    values (?, ?, ?, ?, ?::unit)
                """;

        try (PreparedStatement ps = conn.prepareStatement(attachSql)) {
            for (DishIngredient dishIngredient : ingredients) {
                ps.setInt(1, getNextSerialValue(conn, "dish_ingredient", "id"));
                ps.setInt(2, dishIngredient.getIngredient().getId());
                ps.setInt(3, dishIngredient.getDish().getId());
                ps.setDouble(4, dishIngredient.getQuantity());
                ps.setObject(5, dishIngredient.getUnit());
                ps.addBatch(); // Can be substitute ps.executeUpdate() but bad performance
            }
            ps.executeBatch();
        }
    }

    private List<DishIngredient> findIngredientByDishId(Integer idDish) {
        DBConnection dbConnection = new DBConnection();
        Connection connection = dbConnection.getConnection();
        List<DishIngredient> dishIngredients = new ArrayList<>();
        try {
            PreparedStatement preparedStatement = connection.prepareStatement(
                    """
                            select ingredient.id, ingredient.name, ingredient.price, ingredient.category, di.required_quantity, di.unit
                            from ingredient join dish_ingredient di on di.id_ingredient = ingredient.id where id_dish = ?;
                            """);
            preparedStatement.setInt(1, idDish);
            ResultSet resultSet = preparedStatement.executeQuery();
            while (resultSet.next()) {
                Ingredient ingredient = new Ingredient();
                ingredient.setId(resultSet.getInt("id"));
                ingredient.setName(resultSet.getString("name"));
                ingredient.setPrice(resultSet.getDouble("price"));
                ingredient.setCategory(CategoryEnum.valueOf(resultSet.getString("category")));

                DishIngredient dishIngredient = new DishIngredient();
                dishIngredient.setIngredient(ingredient);
                dishIngredient.setQuantity(resultSet.getObject("required_quantity") == null ? null : resultSet.getDouble("required_quantity"));
                dishIngredient.setUnit(Unit.valueOf(resultSet.getString("unit")));

                dishIngredients.add(dishIngredient);
            }
            dbConnection.closeConnection(connection);
            return dishIngredients;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }


    private String getSerialSequenceName(Connection conn, String tableName, String columnName)
            throws SQLException {

        String sql = "SELECT pg_get_serial_sequence(?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tableName);
            ps.setString(2, columnName);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        }
        return null;
    }

    private int getNextSerialValue(Connection conn, String tableName, String columnName)
            throws SQLException {

        String sequenceName = getSerialSequenceName(conn, tableName, columnName);
        if (sequenceName == null) {
            throw new IllegalArgumentException(
                    "Any sequence found for " + tableName + "." + columnName
            );
        }
        updateSequenceNextValue(conn, tableName, columnName, sequenceName);

        String nextValSql = "SELECT nextval(?)";

        try (PreparedStatement ps = conn.prepareStatement(nextValSql)) {
            ps.setString(1, sequenceName);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private void updateSequenceNextValue(Connection conn, String tableName, String columnName, String sequenceName) throws SQLException {
        String setValSql = String.format(
                "SELECT setval('%s', (SELECT COALESCE(MAX(%s), 0) FROM %s))",
                sequenceName, columnName, tableName
        );

        try (PreparedStatement ps = conn.prepareStatement(setValSql)) {
            ps.executeQuery();
        }
    }
}
