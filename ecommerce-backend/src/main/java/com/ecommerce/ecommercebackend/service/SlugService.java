package com.ecommerce.ecommercebackend.service;

import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.function.Predicate;

@Service
public class SlugService {

    /**
     * Génère un slug unique à partir d'un nom.
     * Si "tshirt-nike" existe déjà, essaie "tshirt-nike-2", "tshirt-nike-3"…
     */
    public String generate(String name, Predicate<String> existsCheck) {
        String base = toSlug(name);
        String slug = base;
        int counter = 2;
        while (existsCheck.test(slug)) {
            slug = base + "-" + counter++;
        }
        return slug;
    }

    private String toSlug(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("[\\p{InCombiningDiacriticalMarks}]", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .trim()
                .replaceAll("[\\s]+", "-")
                .replaceAll("-+", "-");
    }
}