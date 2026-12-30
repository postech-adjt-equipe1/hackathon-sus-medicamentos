package br.gov.sus.medicamentos.busca.infrastructure.config;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import br.gov.sus.medicamentos.busca.adapter.datasource.EnderecoDoCepDTO;
import br.gov.sus.medicamentos.busca.adapter.datasource.LoteEmEstoqueDTO;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

@Configuration
@EnableCaching(order = Ordered.HIGHEST_PRECEDENCE)
public class CacheConfig implements CachingConfigurer {

    public static final String ENDERECOS = "busca.enderecos";
    public static final String LOTES = "busca.lotes";

    private static final Duration VALIDADE_DO_ENDERECO = Duration.ofDays(1);
    private static final Duration VALIDADE_DOS_LOTES = Duration.ofMinutes(10);

    @Bean
    RedisCacheManagerBuilderCustomizer cachesDaBusca(ObjectMapper json) {
        var tipos = json.getTypeFactory();
        return caches -> caches
                .withCacheConfiguration(ENDERECOS,
                        cache(json, tipos.constructType(EnderecoDoCepDTO.class), VALIDADE_DO_ENDERECO))
                .withCacheConfiguration(LOTES, cache(json,
                        tipos.constructCollectionType(List.class, LoteEmEstoqueDTO.class), VALIDADE_DOS_LOTES));
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler();
    }

    private static RedisCacheConfiguration cache(ObjectMapper json, JavaType tipo, Duration validade) {
        return RedisCacheConfiguration.defaultCacheConfig().entryTtl(validade).serializeValuesWith(
                SerializationPair.fromSerializer(new Jackson2JsonRedisSerializer<>(json, tipo)));
    }
}
