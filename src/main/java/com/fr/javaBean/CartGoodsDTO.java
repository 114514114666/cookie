package com.fr.javaBean;

import lombok.Data;

@Data
public class CartGoodsDTO {

    private int id;
    private String goodId;
    private String userName;
    private String intro;
    private int amount;
    private float price;
    private float totalPrice;
    private String cover;
    private String name;
    private String typeName;

}
