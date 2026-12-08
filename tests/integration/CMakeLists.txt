function(sle_add_integration_test targetName sourceFile labels)
    set(options)
    set(oneValueArgs WORKING_DIRECTORY)
    set(multiValueArgs LINK_LIBS)
    cmake_parse_arguments(SLE_IT "${options}" "${oneValueArgs}" "${multiValueArgs}" ${ARGN})

    add_executable(${targetName} ${sourceFile})

    if(MSVC)
        set_property(
            TARGET ${targetName}
            PROPERTY MSVC_RUNTIME_LIBRARY "MultiThreaded$<$<CONFIG:Debug>:Debug>DLL"
        )
    endif()

    if(SLE_IT_LINK_LIBS)
        target_link_libraries(${targetName} PRIVATE ${SLE_IT_LINK_LIBS})
    endif()

    add_test(NAME ${targetName} COMMAND ${targetName})

    set(_allLabels "integration;${labels}")
    set_tests_properties(${targetName} PROPERTIES LABELS "${_allLabels}")

    if(SLE_IT_WORKING_DIRECTORY)
        set_tests_properties(${targetName} PROPERTIES WORKING_DIRECTORY "${SLE_IT_WORKING_DIRECTORY}")
    endif()

endfunction()

# Events
sle_add_integration_test(
    integration_events_happy_path
    events/integration_events_happy_path.cpp
    events
    LINK_LIBS sle::events sle::scene
)

sle_add_integration_test(
    integration_events_edge_path
    events/integration_events_edge_path.cpp
    events
    LINK_LIBS sle::events
)

sle_add_integration_test(
    integration_events_scene_teardown_path
    events/integration_events_scene_teardown_path.cpp
    events
    LINK_LIBS sle::events sle::scene
)

sle_add_integration_test(
    integration_events_scene_lifecycle_order_path
    events/integration_events_scene_lifecycle_order_path.cpp
    events
    LINK_LIBS sle::engine
)

sle_add_integration_test(
    integration_events_scene_switch_invalid_path
    events/integration_events_scene_switch_invalid_path.cpp
    events
    LINK_LIBS sle::engine
)

sle_add_integration_test(
    integration_events_subscription_persistence_path
    events/integration_events_subscription_persistence_path.cpp
    events
    LINK_LIBS sle::engine
)

sle_add_integration_test(
    integration_events_scene_switch_coalescing_path
    events/integration_events_scene_switch_coalescing_path.cpp
    events
    LINK_LIBS sle::engine
)

sle_add_integration_test(
    integration_events_physics_eventbus_swap_path
    events/integration_events_physics_eventbus_swap_path.cpp
    events
    LINK_LIBS sle::physics sle::events
)

# Physics
sle_add_integration_test(
    integration_physics_happy_path
    physics/integration_physics_happy_path.cpp
    physics
    LINK_LIBS sle::physics sle::events
)

sle_add_integration_test(
    integration_physics_edge_path
    physics/integration_physics_edge_path.cpp
    physics
    LINK_LIBS sle::physics
)

sle_add_integration_test(
    integration_physics_contact_deferred_dispatch_path
    physics/integration_physics_contact_deferred_dispatch_path.cpp
    physics
    LINK_LIBS sle::physics sle::events
)

sle_add_integration_test(
    integration_physics_zone_enter_exit_path
    physics/integration_physics_zone_enter_exit_path.cpp
    physics
    LINK_LIBS sle::physics sle::events
)

# Scripting
sle_add_integration_test(
    integration_scripting_happy_path
    scripting/integration_scripting_happy_path.cpp
    scripting
    LINK_LIBS sle::scripting
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_scripting_edge_path
    scripting/integration_scripting_edge_path.cpp
    scripting
    LINK_LIBS sle::scripting
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_scripting_state_machine_api_surface_path
    scripting/integration_scripting_state_machine_api_surface_path.cpp
    scripting
    LINK_LIBS sle::scripting
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

# UI
sle_add_integration_test(
    integration_ui_happy_path
    ui/integration_ui_happy_path.cpp
    ui
    LINK_LIBS sle::ui
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_ui_edge_path
    ui/integration_ui_edge_path.cpp
    ui
    LINK_LIBS sle::ui
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_ui_layout_features_path
    ui/integration_ui_layout_features_path.cpp
    ui
    LINK_LIBS sle::ui
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

# Renderer
sle_add_integration_test(
    integration_renderer_happy_path
    renderer/integration_renderer_happy_path.cpp
    "renderer;windowed"
    LINK_LIBS sle::renderer sle::platform
)

sle_add_integration_test(
    integration_renderer_edge_path
    renderer/integration_renderer_edge_path.cpp
    "renderer;windowed"
    LINK_LIBS sle::renderer sle::platform
)

# Systems
sle_add_integration_test(
    integration_state_machine_happy_path
    systems/integration_state_machine_happy_path.cpp
    systems
    LINK_LIBS sle::engine
)

sle_add_integration_test(
    integration_state_machine_timed_transition_path
    systems/integration_state_machine_timed_transition_path.cpp
    systems
    LINK_LIBS sle::engine
)

sle_add_integration_test(
    integration_state_machine_transition_event_path
    systems/integration_state_machine_transition_event_path.cpp
    systems
    LINK_LIBS sle::engine
)

sle_add_integration_test(
    integration_state_machine_script_callbacks_path
    systems/integration_state_machine_script_callbacks_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_state_machine_script_callbacks_missing_edge_path
    systems/integration_state_machine_script_callbacks_missing_edge_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_state_machine_asset_definition_happy_path
    systems/integration_state_machine_asset_definition_happy_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_state_machine_lua_guard_transition_path
    systems/integration_state_machine_lua_guard_transition_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_animation_interpolation_binding_path
    systems/integration_animation_interpolation_binding_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_animation_vec2_vec4_other_entity_path
    systems/integration_animation_vec2_vec4_other_entity_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_animation_state_machine_clip_map_path
    systems/integration_animation_state_machine_clip_map_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_scene_loader_roundtrip_path
    systems/integration_scene_loader_roundtrip_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_scene_loader_negative_path
    systems/integration_scene_loader_negative_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_tilemap_scene_path
    systems/integration_tilemap_scene_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_tilemap_collision_path
    systems/integration_tilemap_collision_path.cpp
    "physics;systems"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_tilemap_render_path
    renderer/integration_tilemap_render_path.cpp
    "renderer;systems;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)
set_tests_properties(integration_tilemap_render_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_tiled_scene_loader_path
    systems/integration_tiled_scene_loader_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_tiled_chunk_assignment_path
    systems/integration_tiled_chunk_assignment_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_tiled_chunk_map_component_path
    systems/integration_tiled_chunk_map_component_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_tiled_tile_chunk_visibility_path
    systems/integration_tiled_tile_chunk_visibility_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_chunk_ownership_index_path
    systems/integration_chunk_ownership_index_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_chunk_manager_window_path
    systems/integration_chunk_manager_window_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_chunk_activity_tracker_events_path
    systems/integration_chunk_activity_tracker_events_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_chunk_activation_controller_path
    systems/integration_chunk_activation_controller_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_chunk_scene_runtime_state_path
    systems/integration_chunk_scene_runtime_state_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_scripting_animator_api_surface_path
    scripting/integration_scripting_animator_api_surface_path.cpp
    scripting
    LINK_LIBS sle::scripting
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_scripting_audio_api_surface_path
    scripting/integration_scripting_audio_api_surface_path.cpp
    scripting
    LINK_LIBS sle::scripting
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)


sle_add_integration_test(
    integration_runtime_transform_physics_path
    systems/integration_runtime_transform_physics_path.cpp
    "systems;physics;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)
set_tests_properties(integration_runtime_transform_physics_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_events_scene_load_failure_path
    events/integration_events_scene_load_failure_path.cpp
    "events;systems"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_chunk_gameplay_state_path
    systems/integration_chunk_gameplay_state_path.cpp
    "systems;physics;scripting"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_chunk_render_visibility_path
    renderer/integration_chunk_render_visibility_path.cpp
    "renderer;ui;systems;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)
set_tests_properties(integration_chunk_render_visibility_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_scene_invariants_path
    systems/integration_scene_invariants_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)
sle_add_integration_test(
    integration_runtime_shutdown_path
    renderer/integration_runtime_shutdown_path.cpp
    "renderer;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)
set_tests_properties(integration_runtime_shutdown_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_lua_event_ownership_path
    events/integration_lua_event_ownership_path.cpp
    "events;scripting;systems"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_lua_components_path
    scripting/integration_lua_components_path.cpp
    "scripting;systems"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_lua_gameplay_controls_path
    scripting/integration_lua_gameplay_controls_path.cpp
    "scripting;systems"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_lua_mouse_callbacks_path
    scripting/integration_lua_mouse_callbacks_path.cpp
    "scripting;platform;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)
set_tests_properties(integration_lua_mouse_callbacks_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_lua_runtime_lifecycle_path
    scripting/integration_lua_runtime_lifecycle_path.cpp
    "scripting;systems;physics;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)
set_tests_properties(integration_lua_runtime_lifecycle_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_scene_references_path
    systems/integration_scene_references_path.cpp
    "systems;scripting"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_component_schema_parity_path
    systems/integration_component_schema_parity_path.cpp
    "systems;scripting"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_prefabs_path
    systems/integration_prefabs_path.cpp
    "systems;scripting"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_multiple_behaviours_path
    scripting/integration_multiple_behaviours_path.cpp
    "scripting;systems;events"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_hierarchy_physics_path
    systems/integration_hierarchy_physics_path.cpp
    "systems;physics"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_runtime_embedded_preview_path
    systems/integration_runtime_embedded_preview_path.cpp
    "systems;renderer;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY "${PROJECT_SOURCE_DIR}"
)
set_tests_properties(integration_runtime_embedded_preview_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_runtime_embedded_play_path
    systems/integration_runtime_embedded_play_path.cpp
    "systems;scripting;physics;renderer;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY "${PROJECT_SOURCE_DIR}"
)
set_tests_properties(integration_runtime_embedded_play_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_embedded_multiview_path
    systems/integration_embedded_multiview_path.cpp
    "systems;scripting;physics;ui;renderer;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY "${PROJECT_SOURCE_DIR}"
)
set_tests_properties(integration_embedded_multiview_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_editor_grid_path
    systems/integration_editor_grid_path.cpp
    "systems;renderer;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY "${PROJECT_SOURCE_DIR}"
)
set_tests_properties(integration_editor_grid_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_entity_authoring_path
    systems/integration_entity_authoring_path.cpp
    "systems;scene"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY "${PROJECT_SOURCE_DIR}"
)

sle_add_integration_test(
    integration_prefab_package_path
    systems/integration_prefab_package_path.cpp
    "systems;scene"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY "${PROJECT_SOURCE_DIR}"
)

sle_add_integration_test(
    integration_entity_preview_path
    systems/integration_entity_preview_path.cpp
    "systems;renderer;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY "${PROJECT_SOURCE_DIR}"
)
set_tests_properties(integration_entity_preview_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_camera_scene_path
    systems/integration_camera_scene_path.cpp
    "systems;scene;renderer"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY "${PROJECT_SOURCE_DIR}"
)

sle_add_integration_test(
    integration_runtime_scene_play_path
    systems/integration_runtime_scene_play_path.cpp
    "systems;scene;scripting;physics;renderer;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY "${PROJECT_SOURCE_DIR}"
)
set_tests_properties(integration_runtime_scene_play_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_standalone_camera_input_path
    systems/integration_standalone_camera_input_path.cpp
    "systems;platform;ui;renderer;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY "${PROJECT_SOURCE_DIR}"
)
set_tests_properties(integration_standalone_camera_input_path PROPERTIES SKIP_RETURN_CODE 125)

sle_add_integration_test(
    integration_project_runtime_path
    systems/integration_project_runtime_path.cpp
    systems
    LINK_LIBS sle::engine
)
sle_add_integration_test(
    integration_project_play_path
    systems/integration_project_play_path.cpp
    "systems;windowed"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

add_test(NAME integration_distribution_launch_path
    COMMAND ${CMAKE_COMMAND} -DENGINE_APP=$<TARGET_FILE:engine_app>
        -DTEST_ROOT=${CMAKE_CURRENT_BINARY_DIR}
        -P ${CMAKE_CURRENT_SOURCE_DIR}/systems/integration_distribution_launch_path.cmake)
set_tests_properties(integration_distribution_launch_path PROPERTIES LABELS "integration;systems")

sle_add_integration_test(
    integration_game_package_path
    systems/integration_game_package_path.cpp
    systems
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)
foreach(mode IN ITEMS discovery launch)
    add_test(NAME integration_package_${mode}_path
        COMMAND ${CMAKE_COMMAND} -DENGINE_APP=$<TARGET_FILE:engine_app>
            -DSAMPLER_TEST=$<TARGET_FILE:integration_project_play_path>
            -DFIXTURE=$<TARGET_FILE:integration_game_package_path>
            -DSOURCE_ROOT=${PROJECT_SOURCE_DIR} -DTEST_ROOT=${CMAKE_CURRENT_BINARY_DIR} -DMODE=${mode}
            -P ${CMAKE_CURRENT_SOURCE_DIR}/systems/integration_package_launch_path.cmake)
endforeach()
set_tests_properties(integration_package_discovery_path PROPERTIES LABELS "integration;systems")
set_tests_properties(integration_package_launch_path PROPERTIES LABELS "integration;systems;windowed")

if(SLE_BUILD_EDITOR)
    sle_add_integration_test(
        integration_editor_log_queue_path
        editor/integration_editor_log_queue_path.cpp
        editor
        LINK_LIBS sle::core
    )
    target_include_directories(integration_editor_log_queue_path PRIVATE ${CMAKE_SOURCE_DIR}/tools/editor-native)
endif()

sle_add_integration_test(
    integration_editor_lua_host_path
    editor/integration_editor_lua_host_path.cpp
    "editor;scripting"
    LINK_LIBS sle::scripting
)

sle_add_integration_test(
    integration_physics_debug_geometry_path
    systems/integration_physics_debug_geometry_path.cpp
    "systems;physics;renderer"
    LINK_LIBS sle::engine
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_tilemap_streaming_path
    systems/integration_tilemap_streaming_path.cpp
    systems
    LINK_LIBS sle::engine sle::physics
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)

sle_add_integration_test(
    integration_tilemap_geometry_cache_path
    systems/integration_tilemap_geometry_cache_path.cpp
    systems
    LINK_LIBS sle::engine sle::physics
    WORKING_DIRECTORY ${CMAKE_SOURCE_DIR}
)
