package com.electrofurniture.retail.products.service;

import com.electrofurniture.retail.products.entity.Product;
import com.electrofurniture.retail.products.entity.ProductImage;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class ProductImageResolverService {

    public String resolveImageUrl(Product product) {
        if (product == null) {
            return "/images/standard/logo.png";
        }

        // 1. Custom primary uploaded image
        if (product.getImages() != null && !product.getImages().isEmpty()) {
            for (ProductImage img : product.getImages()) {
                if (img.isPrimary() && img.getImageUrl() != null && !img.getImageUrl().isBlank()) {
                    return img.getImageUrl();
                }
            }
            // If none marked primary, return the first
            String first = product.getImages().get(0).getImageUrl();
            if (first != null && !first.isBlank()) {
                return first;
            }
        }

        // 2. Model / SKU specific match
        String sku = product.getSku() != null ? product.getSku().toUpperCase(Locale.ROOT) : "";
        String model = product.getModel() != null ? product.getModel().toUpperCase(Locale.ROOT) : "";

        if (sku.contains("RF") || model.contains("RF")) return "/images/standard/fridge_samsung.png";
        if (sku.contains("SF") || model.contains("SF")) return "/images/standard/sofa_grey.png";
        if (sku.contains("AC") || model.contains("AC")) return "/images/standard/ac_split.png";
        if (sku.contains("TB") || model.contains("TB")) return "/images/standard/dining_table.png";
        if (sku.contains("WM") || model.contains("WM")) return "/images/standard/washer_lg.png";
        if (sku.contains("TV") || model.contains("TV")) return "/images/standard/tv_65.png";
        if (sku.contains("BD") || model.contains("BD")) return "/images/standard/bedroom_set.png";
        if (sku.contains("WR") || model.contains("WR")) return "/images/standard/wardrobe.png";

        // 3. Product Type / Arabic or French Name keywords match
        String name = (product.getNameAr() != null ? product.getNameAr() : "") + " "
                    + (product.getNameFr() != null ? product.getNameFr() : "") + " "
                    + (product.getProductType() != null ? product.getProductType() : "");
        name = name.toLowerCase(Locale.ROOT);

        if (name.contains("ثلاج") || name.contains("refrigerat") || name.contains("frigo")) {
            return "/images/standard/fridge_samsung.png";
        }
        if (name.contains("كنب") || name.contains("صوفا") || name.contains("sofa") || name.contains("salon")) {
            return "/images/standard/sofa_grey.png";
        }
        if (name.contains("غسال") || name.contains("washer") || name.contains("lave-linge")) {
            return "/images/standard/washer_lg.png";
        }
        if (name.contains("مكيف") || name.contains("تكييف") || name.contains("climat") || name.contains("air condition")) {
            return "/images/standard/ac_split.png";
        }
        if (name.contains("شاش") || name.contains("تلفزيون") || name.contains("tv") || name.contains("televis")) {
            return "/images/standard/tv_65.png";
        }
        if (name.contains("سرير") || name.contains("نوم") || name.contains("bed") || name.contains("chambre")) {
            return "/images/standard/bedroom_set.png";
        }
        if (name.contains("طاول") || name.contains("طعام") || name.contains("table")) {
            return "/images/standard/dining_table.png";
        }
        if (name.contains("خزان") || name.contains("دولاب") || name.contains("wardrobe") || name.contains("armoire")) {
            return "/images/standard/wardrobe.png";
        }

        // 4. Category Fallback
        if (product.getCategory() != null) {
            String catName = (product.getCategory().getNameAr() != null ? product.getCategory().getNameAr() : "") + " "
                           + (product.getCategory().getNameFr() != null ? product.getCategory().getNameFr() : "");
            catName = catName.toLowerCase(Locale.ROOT);

            if (catName.contains("أثاث") || catName.contains("meuble") || catName.contains("furniture")) {
                return "/images/standard/sofa_grey.png";
            }
            if (catName.contains("كهربائ") || catName.contains("électr") || catName.contains("appliance")) {
                return "/images/standard/fridge_samsung.png";
            }
        }

        // 5. Generic Fallback
        return "/images/standard/logo.png";
    }
}
