public enum DishTypeEnum{
    START("Entree"),
    MAIN("Plat principal"),
    DESSERT("Dessert");

    private final String dishLabel;

    private DishTypeEnum(String dishLabel){
        this.dishLabel = dishLabel;
    }
    public static DishTypeEnum fromDsihLabel(String label){
        for(DishTypeEnum type : values()){
            if(type.dishLabel.equalsIgnoreCase(label)){
                return type;
            }
        }
        throw new IllegalArgumentException("Type de plat non reconnu" + label);
    }
}