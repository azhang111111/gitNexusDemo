package com.example.controller;


import com.example.entity.ServicePackage;
import com.example.service.PackageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/packages")
public class PackageController {

    @Autowired
    private PackageService packageService;

    @GetMapping
    public List<ServicePackage> getAllPackages() {
        return packageService.getAllPackages();
    }

    @GetMapping("/{id}")
    public ServicePackage getPackageById(@PathVariable Long id) {
        return packageService.getPackageById(id);
    }

    @GetMapping("/available")
    public List<ServicePackage> getAvailablePackages() {
        return packageService.getAvailablePackages();
    }

}
