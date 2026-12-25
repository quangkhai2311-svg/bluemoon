package vn.edu.hust.bluemoon.cauhinh.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.AopProxyUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.util.ReflectionUtils;
import vn.edu.hust.bluemoon.VoiQuyenQuanTri;

/** Mọi hàm @Cacheable của ứng dụng, kể cả hàm thêm sau này: bảng nó thật sự đọc phải nằm trong luật xóa. */
@VoiQuyenQuanTri
@SpringBootTest
class QuanHeCacheTest {

    @Autowired ApplicationContext ctx;
    @Autowired List<KhaiBaoCache> khaiBao;

    @Test
    void khaiThieuBatKyBangNaoThiKhongDuocCat() throws Exception {
        int soHam = 0;
        for (String ten : ctx.getBeanDefinitionNames()) {
            Object bean = ctx.getBean(ten);
            for (var ham : ReflectionUtils.getUniqueDeclaredMethods(AopProxyUtils.ultimateTargetClass(bean))) {
                Cacheable c = AnnotatedElementUtils.findMergedAnnotation(ham, Cacheable.class);
                if (c == null) continue;
                assertThat(c.sync()).as("%s phải dùng sync = true, nếu không chốt cache không biết giá trị đọc từ lúc nào", ham).isTrue();
                Object[] doiSo = new Object[ham.getParameterCount()];
                for (int i = 0; i < doiSo.length; i++) {
                    assertThat(ham.getParameterTypes()[i]).as("chỉ dẫn cách gọi %s cho test này", ham).isEqualTo(String.class);
                    doiSo[i] = "admin";
                }
                KhaiBaoCache k = khaiBao.stream().filter(x -> x.ten().equals(c.cacheNames()[0])).findFirst().orElseThrow();
                assertThat(duocCat(k, bean, ham, doiSo)).as("%s đọc bảng mà cache '%s' không khai trong xoaKhi", ham, k.ten()).isTrue();
                for (var bo : k.xoaKhi().keySet()) {
                    var thieu = new HashMap<>(k.xoaKhi());
                    thieu.remove(bo);
                    assertThat(duocCat(new KhaiBaoCache(k.ten(), k.toiDa(), k.motMay(), k.l1(), thieu), bean, ham, doiSo))
                            .as("bỏ khai báo %s của cache '%s' mà không ai biết", bo.getSimpleName(), k.ten()).isFalse();
                }
                soHam++;
            }
        }
        assertThat(soHam).isEqualTo(khaiBao.size());
    }

    private boolean duocCat(KhaiBaoCache k, Object bean, java.lang.reflect.Method ham, Object[] doiSo) {
        ctx.getBean(org.springframework.cache.CacheManager.class).getCache(k.ten()).clear();
        var rieng = CacheConfig.taoCaffeineCache(k, k.motMay());
        rieng.get("x", () -> ham.invoke(bean, doiSo));
        return rieng.get("x") != null;
    }
}
