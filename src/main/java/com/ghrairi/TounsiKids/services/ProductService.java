package com.ghrairi.TounsiKids.services;

import com.ghrairi.TounsiKids.models.Product;
import com.ghrairi.TounsiKids.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

import java.util.List;
import java.util.Optional;

@Service
public class ProductService {
    @Autowired
    private ProductRepository productRepository;
    public List<Product> getAllProducts() {
           return productRepository.findAll();
    }
    public Optional<Product> getProductById(Long id) {
        return productRepository.findById(id);
    }
    public Product addProduct(Product product) {
        if (product.getPublishDate() == null) {
            product.setPublishDate(LocalDate.now());
        }
        return productRepository.save(product);
    }
    public Product updateProduct(Product product,Long id) {
        Optional<Product> existingProduct = productRepository.findById(id);
        if (existingProduct.isPresent()) {
            Product updatedProduct = existingProduct.get();
            updatedProduct.setName(product.getName());
            updatedProduct.setDescription(product.getDescription());
            updatedProduct.setPrice(product.getPrice());
            updatedProduct.setStock(product.getStock());
            updatedProduct.setImageUrl(product.getImageUrl());
            return productRepository.save(updatedProduct);

        }
        else {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit non trouvé avec l'ID : " + id);
        }
    }

public void deleteProduct(Long id) {
        productRepository.deleteById(id);
}

}
