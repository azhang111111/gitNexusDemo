package com.example.controller;

import com.example.entity.Banner;
import com.example.entity.Carousel;
import com.example.entity.ProductImage;
import com.example.entity.ServicePackage;
import com.example.service.PackageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PackageController {

    @Autowired
    private PackageService packageService;

    @GetMapping("/packages")
    public List<ServicePackage> getAllPackages() {
        return packageService.getAllPackages();
    }

    @GetMapping("/packages/{id}")
    public ServicePackage getPackageById(@PathVariable Long id) {
        return packageService.getPackageById(id);
    }

    @GetMapping("/packages/available")
    public List<ServicePackage> getAvailablePackages() {
        return packageService.getAvailablePackages();
    }

    @GetMapping("/packages/{id}/availability")
    public Map<String, Boolean> getPackageAvailability(@PathVariable Long id) {
        return Collections.singletonMap("available", packageService.isPackageAvailable(id));
    }

    @GetMapping("/banners")
    public List<Banner> getBanners(@RequestParam(required = false) Boolean active) {
        if (active != null && active) {
            return packageService.getActiveBanners();
        }
        return packageService.getAllBanners();
    }

    @GetMapping("/banners/{id}")
    public Banner getBannerById(@PathVariable Long id) {
        return packageService.getBannerById(id);
    }

    @PostMapping("/banners")
    public Banner createBanner(@RequestBody Banner banner) {
        return packageService.createBanner(banner);
    }

    @PutMapping("/banners/{id}")
    public Banner updateBanner(@PathVariable Long id, @RequestBody Banner banner) {
        return packageService.updateBanner(id, banner);
    }

    @DeleteMapping("/banners/{id}")
    public Map<String, Object> deleteBanner(@PathVariable Long id) {
        boolean success = packageService.deleteBanner(id);
        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        result.put("message", success ? "删除成功" : "删除失败");
        return result;
    }

    @GetMapping("/carousels")
    public List<Carousel> getCarousels(@RequestParam(required = false) Boolean active) {
        if (active != null && active) {
            return packageService.getActiveCarousels();
        }
        return packageService.getAllCarousels();
    }

    @GetMapping("/carousels/{id}")
    public Carousel getCarouselById(@PathVariable Long id) {
        return packageService.getCarouselById(id);
    }

    @PostMapping("/carousels")
    public Carousel createCarousel(@RequestBody Carousel carousel) {
        return packageService.createCarousel(carousel);
    }

    @PutMapping("/carousels/{id}")
    public Carousel updateCarousel(@PathVariable Long id, @RequestBody Carousel carousel) {
        return packageService.updateCarousel(id, carousel);
    }

    @DeleteMapping("/carousels/{id}")
    public Map<String, Object> deleteCarousel(@PathVariable Long id) {
        boolean success = packageService.deleteCarousel(id);
        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        result.put("message", success ? "删除成功" : "删除失败");
        return result;
    }

    @GetMapping("/product-images")
    public List<ProductImage> getProductImages(@RequestParam(required = false) Long packageId) {
        if (packageId != null) {
            return packageService.getProductImagesByPackageId(packageId);
        }
        return packageService.getMainImages();
    }

    @GetMapping("/product-images/{id}")
    public ProductImage getProductImageById(@PathVariable Long id) {
        return packageService.getProductImageById(id);
    }

    @PostMapping("/product-images")
    public ProductImage createProductImage(@RequestBody ProductImage image) {
        return packageService.createProductImage(image);
    }

    @DeleteMapping("/product-images/{id}")
    public Map<String, Object> deleteProductImage(@PathVariable Long id) {
        boolean success = packageService.deleteProductImage(id);
        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        result.put("message", success ? "删除成功" : "删除失败");
        return result;
    }

}
