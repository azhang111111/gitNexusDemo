package com.example.service;

import com.example.entity.Banner;
import com.example.entity.Carousel;
import com.example.entity.ProductImage;
import com.example.entity.ServicePackage;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
public class PackageService {

    private final Map<Long, ServicePackage> packageMap = new ConcurrentHashMap<>();
    private final Map<Long, Banner> bannerMap = new ConcurrentHashMap<>();
    private final Map<Long, Carousel> carouselMap = new ConcurrentHashMap<>();
    private final Map<Long, ProductImage> productImageMap = new ConcurrentHashMap<>();
    private final AtomicLong bannerIdGenerator = new AtomicLong(1);
    private final AtomicLong carouselIdGenerator = new AtomicLong(1);
    private final AtomicLong productImageIdGenerator = new AtomicLong(1);

    public PackageService() {
        initMockData();
    }

    private void initMockData() {
        ServicePackage package1 = new ServicePackage(1L, "PKG-BASIC-001", "OFF-SUB-2024", "基础套餐", "包含基础功能", new BigDecimal("99.00"), 30, 1);
        ServicePackage package2 = new ServicePackage(2L, "PKG-PREMIUM-001", "OFF-SUB-2024", "高级套餐", "包含高级功能", new BigDecimal("199.00"), 90, 1);
        ServicePackage package3 = new ServicePackage(3L, "PKG-LUXURY-001", "OFF-SUB-2024", "豪华套餐", "包含所有功能", new BigDecimal("299.00"), 365, 1);
        ServicePackage package4 = new ServicePackage(4L, "PKG-TRIAL-001", "OFF-TRIAL-2024", "体验套餐", "7天体验", new BigDecimal("9.90"), 7, 0);
        packageMap.put(1L, package1);
        packageMap.put(2L, package2);
        packageMap.put(3L, package3);
        packageMap.put(4L, package4);

        LocalDateTime now = LocalDateTime.now();
        Banner banner1 = new Banner(1L, "限时特惠", "https://neeko-copilot.bytedance.net/api/text_to_image?prompt=promotional%20banner%20for%20limited%20time%20offer%20with%20discount%20tag&image_size=landscape_16_9", "/api/packages", 1, 1, now, now);
        Banner banner2 = new Banner(2L, "新用户专享", "https://neeko-copilot.bytedance.net/api/text_to_image?prompt=new%20user%20special%20offer%20banner%20colorful%20design&image_size=landscape_16_9", "/api/packages", 2, 1, now, now);
        bannerMap.put(1L, banner1);
        bannerMap.put(2L, banner2);

        Carousel carousel1 = new Carousel(1L, "热门推荐", "https://neeko-copilot.bytedance.net/api/text_to_image?prompt=hot%20products%20carousel%20image%20with%20premium%20package&image_size=landscape_16_9", "/api/packages/1", 1, 1, now, now);
        Carousel carousel2 = new Carousel(2L, "限时抢购", "https://neeko-copilot.bytedance.net/api/text_to_image?prompt=limited%20time%20sale%20carousel%20banner%20red%20theme&image_size=landscape_16_9", "/api/packages/2", 2, 1, now, now);
        Carousel carousel3 = new Carousel(3L, "会员福利", "https://neeko-copilot.bytedance.net/api/text_to_image?prompt=vip%20member%20benefits%20carousel%20golden%20theme&image_size=landscape_16_9", "/api/packages/3", 3, 1, now, now);
        carouselMap.put(1L, carousel1);
        carouselMap.put(2L, carousel2);
        carouselMap.put(3L, carousel3);

        ProductImage image1 = new ProductImage(1L, 1L, "https://neeko-copilot.bytedance.net/api/text_to_image?prompt=basic%20package%20product%20image%20simple%20clean%20design&image_size=square", "MAIN", 1, now);
        ProductImage image2 = new ProductImage(2L, 1L, "https://neeko-copilot.bytedance.net/api/text_to_image?prompt=basic%20package%20features%20illustration&image_size=square", "FEATURE", 2, now);
        ProductImage image3 = new ProductImage(3L, 2L, "https://neeko-copilot.bytedance.net/api/text_to_image?prompt=premium%20package%20product%20image%20elegant%20design&image_size=square", "MAIN", 1, now);
        ProductImage image4 = new ProductImage(4L, 3L, "https://neeko-copilot.bytedance.net/api/text_to_image?prompt=luxury%20package%20product%20image%20premium%20gold%20theme&image_size=square", "MAIN", 1, now);
        productImageMap.put(1L, image1);
        productImageMap.put(2L, image2);
        productImageMap.put(3L, image3);
        productImageMap.put(4L, image4);
        productImageIdGenerator.set(5);
    }

    public boolean isPackageAvailable(Long id) {
        ServicePackage pkg = packageMap.get(id);
        return pkg != null && pkg.getStatus().equals(1);
    }

    public List<ServicePackage> getAllPackages() {
        return new ArrayList<>(packageMap.values());
    }

    public ServicePackage getPackageById(Long id) {
        return packageMap.get(id);
    }

    public List<ServicePackage> getAvailablePackages() {
        List<ServicePackage> result = new ArrayList<>();
        for (ServicePackage pkg : packageMap.values()) {
            if (pkg.getStatus().equals(1)) {
                result.add(pkg);
            }
        }
        return result;
    }

    public Banner createBanner(Banner banner) {
        Long id = bannerIdGenerator.getAndIncrement();
        LocalDateTime now = LocalDateTime.now();
        banner.setId(id);
        banner.setCreateTime(now);
        banner.setUpdateTime(now);
        bannerMap.put(id, banner);
        return banner;
    }

    public Banner getBannerById(Long id) {
        return bannerMap.get(id);
    }

    public List<Banner> getAllBanners() {
        return bannerMap.values().stream()
                .sorted(Comparator.comparing(Banner::getSortOrder))
                .collect(Collectors.toList());
    }

    public List<Banner> getActiveBanners() {
        return bannerMap.values().stream()
                .filter(b -> b.getStatus().equals(1))
                .sorted(Comparator.comparing(Banner::getSortOrder))
                .collect(Collectors.toList());
    }

    public Banner updateBanner(Long id, Banner banner) {
        Banner existing = bannerMap.get(id);
        if (existing == null) {
            return null;
        }
        if (banner.getTitle() != null) {
            existing.setTitle(banner.getTitle());
        }
        if (banner.getImageUrl() != null) {
            existing.setImageUrl(banner.getImageUrl());
        }
        if (banner.getLinkUrl() != null) {
            existing.setLinkUrl(banner.getLinkUrl());
        }
        if (banner.getSortOrder() != null) {
            existing.setSortOrder(banner.getSortOrder());
        }
        if (banner.getStatus() != null) {
            existing.setStatus(banner.getStatus());
        }
        existing.setUpdateTime(LocalDateTime.now());
        return existing;
    }

    public boolean deleteBanner(Long id) {
        return bannerMap.remove(id) != null;
    }

    public Carousel createCarousel(Carousel carousel) {
        Long id = carouselIdGenerator.getAndIncrement();
        LocalDateTime now = LocalDateTime.now();
        carousel.setId(id);
        carousel.setCreateTime(now);
        carousel.setUpdateTime(now);
        carouselMap.put(id, carousel);
        return carousel;
    }

    public Carousel getCarouselById(Long id) {
        return carouselMap.get(id);
    }

    public List<Carousel> getAllCarousels() {
        return carouselMap.values().stream()
                .sorted(Comparator.comparing(Carousel::getSortOrder))
                .collect(Collectors.toList());
    }

    public List<Carousel> getActiveCarousels() {
        return carouselMap.values().stream()
                .filter(c -> c.getStatus().equals(1))
                .sorted(Comparator.comparing(Carousel::getSortOrder))
                .collect(Collectors.toList());
    }

    public Carousel updateCarousel(Long id, Carousel carousel) {
        Carousel existing = carouselMap.get(id);
        if (existing == null) {
            return null;
        }
        if (carousel.getTitle() != null) {
            existing.setTitle(carousel.getTitle());
        }
        if (carousel.getImageUrl() != null) {
            existing.setImageUrl(carousel.getImageUrl());
        }
        if (carousel.getLinkUrl() != null) {
            existing.setLinkUrl(carousel.getLinkUrl());
        }
        if (carousel.getSortOrder() != null) {
            existing.setSortOrder(carousel.getSortOrder());
        }
        if (carousel.getStatus() != null) {
            existing.setStatus(carousel.getStatus());
        }
        existing.setUpdateTime(LocalDateTime.now());
        return existing;
    }

    public boolean deleteCarousel(Long id) {
        return carouselMap.remove(id) != null;
    }

    public ProductImage createProductImage(ProductImage image) {
        Long id = productImageIdGenerator.getAndIncrement();
        image.setId(id);
        image.setCreateTime(LocalDateTime.now());
        productImageMap.put(id, image);
        return image;
    }

    public ProductImage getProductImageById(Long id) {
        return productImageMap.get(id);
    }

    public List<ProductImage> getProductImagesByPackageId(Long packageId) {
        return productImageMap.values().stream()
                .filter(img -> img.getPackageId().equals(packageId))
                .sorted(Comparator.comparing(ProductImage::getSortOrder))
                .collect(Collectors.toList());
    }

    public List<ProductImage> getMainImages() {
        return productImageMap.values().stream()
                .filter(img -> "MAIN".equals(img.getImageType()))
                .collect(Collectors.toList());
    }

    public boolean deleteProductImage(Long id) {
        return productImageMap.remove(id) != null;
    }

}
