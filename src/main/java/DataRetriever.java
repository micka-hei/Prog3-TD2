import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DataRetriever {
    private DBConnection dbConnection;

    public DataRetriever() {
        this.dbConnection = new DBConnection();
    }

    public Dish findDishById(Integer id) {
        Dish dish = null;
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = dbConnection.getConnection();

            String sqlDish = "SELECT * FROM dish WHERE id = ?";
            pstmt = conn.prepareStatement(sqlDish);
            pstmt.setInt(1, id);
            rs = pstmt.executeQuery();

            if (rs.next()) {
                dish = new Dish();
                dish.setId(rs.getString("id"));
                dish.setName(rs.getString("name"));
                dish.setType(DishTypeEnum.valueOf(rs.getString("type")));

                List<String> ingredients = new ArrayList<>();
                String sqlIngredients = "SELECT i.name FROM ingredient i " +
                        "JOIN dish_ingredient di ON i.id = di.ingredient_id " +
                        "WHERE di.dish_id = ?";

                try (PreparedStatement pstmt2 = conn.prepareStatement(sqlIngredients)) {
                    pstmt2.setString(1, dish.getId());
                    ResultSet rs2 = pstmt2.executeQuery();

                    while (rs2.next()) {
                        ingredients.add(rs2.getString("name"));
                    }
                }
                dish.setIngredients(ingredients);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(rs, pstmt, conn);
        }

        return dish;
    }

    public List<Ingredient> findIngredient(int page, int size) {
        List<Ingredient> ingredients = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = dbConnection.getConnection();
            int offset = (page - 1) * size;

            String sql = "SELECT * FROM ingredient LIMIT ? OFFSET ?";
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, size);
            pstmt.setInt(2, offset);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                Ingredient ingredient = new Ingredient();
                ingredient.setId(rs.getInt("id"));
                ingredient.setName(rs.getString("name"));
                ingredient.setPrice(rs.getDouble("price"));
                ingredient.setCategory(CategoryEnum.valueOf(rs.getString("category")));
                ingredients.add(ingredient);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(rs, pstmt, conn);
        }

        return ingredients;
    }

    public List<Ingredient> createIngredient(List<Ingredient> newIngredients) {
        List<Ingredient> createdIngredients = new ArrayList<>();
        Connection conn = null;
        PreparedStatement checkStmt = null;
        PreparedStatement insertStmt = null;
        ResultSet rs = null;

        try {
            conn = dbConnection.getConnection();
            conn.setAutoCommit(false);

            String checkSql = "SELECT name FROM ingredient WHERE name = ?";
            checkStmt = conn.prepareStatement(checkSql);

            String insertSql = "INSERT INTO ingredient (name, price, category) VALUES (?, ?, ?)";
            insertStmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);

            for (Ingredient ingredient : newIngredients) {
                checkStmt.setString(1, ingredient.getName());
                rs = checkStmt.executeQuery();

                if (rs.next()) {
                    conn.rollback();
                    throw new RuntimeException("L'ingrédient existe déjà : " + ingredient.getName());
                }

                insertStmt.setString(1, ingredient.getName());
                insertStmt.setDouble(2, ingredient.getPrice());
                insertStmt.setString(3, ingredient.getCategory().name());
                insertStmt.executeUpdate();

                ResultSet generatedKeys = insertStmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    ingredient.setId(generatedKeys.getInt(1));
                    createdIngredients.add(ingredient);
                }
            }

            conn.commit();
        } catch (SQLException e) {
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            throw new RuntimeException("Erreur lors de la création des ingrédients", e);
        } finally {
            closeResources(rs, checkStmt, null);
            closeResources(null, insertStmt, conn);
        }

        return createdIngredients;
    }

    public Dish saveDish(Dish dishToSave) {
        Connection conn = null;
        PreparedStatement checkStmt = null;
        PreparedStatement dishStmt = null;
        PreparedStatement linkStmt = null;
        PreparedStatement deleteLinksStmt = null;
        ResultSet rs = null;

        try {
            conn = dbConnection.getConnection();
            conn.setAutoCommit(false);

            String checkSql = "SELECT id FROM dish WHERE id = ?";
            checkStmt = conn.prepareStatement(checkSql);
            checkStmt.setString(1, dishToSave.getId());
            rs = checkStmt.executeQuery();

            if (rs.next()) {
                String updateSql = "UPDATE dish SET name = ?, type = ? WHERE id = ?";
                dishStmt = conn.prepareStatement(updateSql);
                dishStmt.setString(1, dishToSave.getName());
                dishStmt.setString(2, dishToSave.getType().name());
                dishStmt.setString(3, dishToSave.getId());
                dishStmt.executeUpdate();
            } else {
                String insertSql = "INSERT INTO dish (id, name, type) VALUES (?, ?, ?)";
                dishStmt = conn.prepareStatement(insertSql);
                dishStmt.setString(1, dishToSave.getId());
                dishStmt.setString(2, dishToSave.getName());
                dishStmt.setString(3, dishToSave.getType().name());
                dishStmt.executeUpdate();
            }

            String deleteLinksSql = "DELETE FROM dish_ingredient WHERE dish_id = ?";
            deleteLinksStmt = conn.prepareStatement(deleteLinksSql);
            deleteLinksStmt.setString(1, dishToSave.getId());
            deleteLinksStmt.executeUpdate();

            if (dishToSave.getIngredients() != null && !dishToSave.getIngredients().isEmpty()) {
                String linkSql = "INSERT INTO dish_ingredient (dish_id, ingredient_id) VALUES (?, ?)";
                linkStmt = conn.prepareStatement(linkSql);

                for (String ingredientName : dishToSave.getIngredients()) {
                    String getIngredientIdSql = "SELECT id FROM ingredient WHERE name = ?";
                    try (PreparedStatement getIngStmt = conn.prepareStatement(getIngredientIdSql)) {
                        getIngStmt.setString(1, ingredientName);
                        ResultSet ingRs = getIngStmt.executeQuery();

                        if (ingRs.next()) {
                            linkStmt.setString(1, dishToSave.getId());
                            linkStmt.setInt(2, ingRs.getInt("id"));
                            linkStmt.executeUpdate();
                        }
                    }
                }
            }

            conn.commit();
            return findDishById(Integer.parseInt(dishToSave.getId()));

        } catch (SQLException e) {
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            throw new RuntimeException("Erreur lors de la sauvegarde du plat", e);
        } finally {
            closeResources(rs, checkStmt, null);
            closeResources(null, dishStmt, null);
            closeResources(null, linkStmt, null);
            closeResources(null, deleteLinksStmt, conn);
        }
    }

    public List<Dish> findDishsByIngredientName(String ingredientName) {
        List<Dish> dishes = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = dbConnection.getConnection();

            String sql = "SELECT d.* FROM dish d " +
                    "JOIN dish_ingredient di ON d.id = di.dish_id " +
                    "JOIN ingredient i ON di.ingredient_id = i.id " +
                    "WHERE i.name LIKE ?";

            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, "%" + ingredientName + "%");
            rs = pstmt.executeQuery();

            while (rs.next()) {
                Dish dish = new Dish();
                dish.setId(rs.getString("id"));
                dish.setName(rs.getString("name"));
                dish.setType(DishTypeEnum.valueOf(rs.getString("type")));

                List<String> ingredients = new ArrayList<>();
                String ingredientsSql = "SELECT i.name FROM ingredient i " +
                        "JOIN dish_ingredient di ON i.id = di.ingredient_id " +
                        "WHERE di.dish_id = ?";

                try (PreparedStatement pstmt2 = conn.prepareStatement(ingredientsSql)) {
                    pstmt2.setString(1, dish.getId());
                    ResultSet rs2 = pstmt2.executeQuery();

                    while (rs2.next()) {
                        ingredients.add(rs2.getString("name"));
                    }
                }
                dish.setIngredients(ingredients);
                dishes.add(dish);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(rs, pstmt, conn);
        }

        return dishes;
    }

    public List<Ingredient> findIngredientByCriteria(String ingredientName, CategoryEnum category,
                                                     String dishName, int page, int size) {
        List<Ingredient> ingredients = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = dbConnection.getConnection();
            int offset = (page - 1) * size;

            StringBuilder sql = new StringBuilder("SELECT DISTINCT i.* FROM ingredient i ");
            List<Object> params = new ArrayList<>();

            if (dishName != null && !dishName.isEmpty()) {
                sql.append("JOIN dish_ingredient di ON i.id = di.ingredient_id ");
                sql.append("JOIN dish d ON di.dish_id = d.id ");
            }

            sql.append("WHERE 1=1 ");

            if (ingredientName != null && !ingredientName.isEmpty()) {
                sql.append("AND i.name LIKE ? ");
                params.add("%" + ingredientName + "%");
            }

            if (category != null) {
                sql.append("AND i.category = ? ");
                params.add(category.name());
            }

            if (dishName != null && !dishName.isEmpty()) {
                sql.append("AND d.name LIKE ? ");
                params.add("%" + dishName + "%");
            }

            sql.append("LIMIT ? OFFSET ?");
            params.add(size);
            params.add(offset);

            pstmt = conn.prepareStatement(sql.toString());

            for (int i = 0; i < params.size(); i++) {
                pstmt.setObject(i + 1, params.get(i));
            }

            rs = pstmt.executeQuery();

            while (rs.next()) {
                Ingredient ingredient = new Ingredient();
                ingredient.setId(rs.getInt("id"));
                ingredient.setName(rs.getString("name"));
                ingredient.setPrice(rs.getDouble("price"));
                ingredient.setCategory(CategoryEnum.valueOf(rs.getString("category")));
                ingredients.add(ingredient);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            closeResources(rs, pstmt, conn);
        }

        return ingredients;
    }

    private void closeResources(ResultSet rs, PreparedStatement pstmt, Connection conn) {
        try {
            if (rs != null) rs.close();
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}