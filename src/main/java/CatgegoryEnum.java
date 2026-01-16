public enum CategoryEnum {
    VEGETABLE("vegetale"),
    ANIMAL("animal"),
    OTHER("autre"),
    DAIRY("laitier");

    private final String dishLabel;

    CategoryEnum(String dishLabel){
        this.dishLabel = dishLabel;
    }
    public static CategoryEnum fromCategoryLabel(String label){
        for(CategoryEnum type : values()){
            if(type.dishLabel.equalsIgnoreCase(label)){
                return type;
            }
        }
        throw new IllegalArgumentException("Type de category non reconnu" + label);
    }
}
