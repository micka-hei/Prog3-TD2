import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class Dish {
    private String id;
    private String name;
    private DishTypeEnum type;
    private List<String> ingredients;

    public Dish(DishTypeEnum type, String name, List<String> ingredients, String id) {
        this.type = type;
        this.name = name;
        this.ingredients = new ArrayList<>();
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public DishTypeEnum getType() {
        return type;
    }

    public List<String> getIngredients() {
        return ingredients;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setType(DishTypeEnum type) {
        this.type = type;
    }

    public void addIngredient(String ingredient) {
        ingredients.add(ingredient);
    }

    public void setIngredients(List<String> ingredients) {
        this.ingredients = ingredients;
    }

    public double getDishCost() {
        if (ingredients == null || ingredients.isEmpty()) {
            return 0.0;
        }

        return calculerCoutTotal();
    }

    private double calculerCoutTotal() {
        double coutTotal = 0.0;
        HashMap<String, Double> prixIngredients = getPrixIngredients();

        for (String nomIngredient : ingredients) {
            Double prix = prixIngredients.get(nomIngredient);
            if (prix != null) {
                coutTotal += prix;
            } else {
                System.out.println("Prix non trouvé pour l'ingrédient: " + nomIngredient);
            }
        }

        return coutTotal;
    }

    private HashMap<String, Double> getPrixIngredients() {
        HashMap<String, Double> prix = new HashMap<>();

        prix.put("Laitue", 800.00);
        prix.put("Tomate", 600.00);
        prix.put("Poulet", 4500.00);
        prix.put("Chocolat", 3000.00);
        prix.put("Beurre", 2500.00);
        return prix;
    }
}